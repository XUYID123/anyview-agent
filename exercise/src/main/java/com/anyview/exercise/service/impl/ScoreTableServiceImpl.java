package com.anyview.exercise.service.impl;

import com.anyview.dao.ClassDao;
import com.anyview.dao.ExerciseDao;
import com.anyview.dao.ScoreTableDao;
import com.anyview.dao.StudentDao;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.ScoreTableDto;
import com.anyview.dto.StuScore;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.Exercise;
import com.anyview.entity.ScoreTable;
import com.anyview.entity.Student;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.ExerciseService;
import com.anyview.exercise.service.ScoreTableService;
import com.anyview.exercise.service.constant.ManualStatusConstant;
import com.anyview.exercise.util.ExcelUtil;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import io.netty.util.internal.ObjectUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
public class ScoreTableServiceImpl extends BaseServiceImpl<Long, ScoreTable> implements ScoreTableService {

    @Autowired
    private ScoreTableDao scoreTableDao;

    @Autowired
    private ExerciseDao exerciseDao;

    @Autowired
    private StudentDao studentDao;

    @Autowired
    private ClassDao classDao;

    @Autowired
    private ExerciseService exerciseService;

    @Override
    @PostConstruct
    public void setBaseDao() {
        this.baseDao = scoreTableDao;
    }

    @Override
    public ScoreTable findBySVC(Long studentId, Long schemeId, Long classId) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("sid", studentId);
        map.put("vid", schemeId);
        map.put("cid", classId);
        return find(map);
    }

    @Override
    public List<ScoreTable> findByVidAndCid(Long vid, Long cid) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("vid", vid);
        map.put("cid", cid);
        return findList(map);
    }

    @Override
    public void updateAll(List<ScoreTable> scoreTables) {
        for (ScoreTable scoreTable : scoreTables) {
            scoreTableDao.update(scoreTable);
        }
    }

    @Override
    public AnyviewPageInfo<ScoreTableDto> studentDataListOfScheme(Long teacherId, String term, Long courseId, Long schemeId, Long classId, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        // TODO: 兼容labExercise
        ClassEntity cla = classDao.find(classId);
        List<Student> students = studentDao.findByClassId(classId);
        if (students == null || students.size() <= 0) {
            return PageUtil.toPage(new ArrayList<>(), pageNumber, pageSize);
        }
        students = students.stream()
                // 筛选
                .filter(s -> search == null || "".equals(search) || s.getUsername().contains(search) || s.getName().contains(search))
                .collect(Collectors.toList());
        // 获取分数表
        HashMap<String, Long> param = new HashMap<>();
        param.put(ScoreTableDao.PARAM_VID, schemeId);
        param.put(ScoreTableDao.PARAM_CID, classId);
        List<ScoreTable> scoreTables = scoreTableDao.findByParams(param);

        Map<Long, ScoreTable> stuScoreMap = scoreTables.stream().collect(Collectors.toMap(ScoreTable::getSid, t -> t));
        // 获取数据
        List<Exercise> exercises =  exerciseDao.findListBySchemeIdAndClassIds(schemeId, Collections.singletonList(classId),true);
        if (exercises == null || exercises.size() <= 0) {
            log.info("作业表{}班级{}没有做题数据", schemeId, classId);
            throw new DataSimpleException("该班没有做题数据");
        }
        Map<Long, List<Exercise>> stuExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getSid));
        // 新生成，异步插入
        List<ScoreTable> needInsert = Collections.synchronizedList(new LinkedList<>());
        // 成绩表
        List<ScoreTableDto> dtos = Collections.synchronizedList(new LinkedList<>());
        Integer practiceProportion = scoreTableDao.findPracticeProportion(schemeId, classId);
        Integer processProportion = scoreTableDao.findProcessProportion(schemeId, classId);
//        for (Student student : students) {
//            ScoreTable scoreTable = stuScoreMap.get(student.getId());
//            List<Exercise> stuExercise = stuExeMap.get(student.getId());
//            if (stuExercise == null || stuExercise.size() <= 0) {
//                log.info("作业表{}班级{}学生{}没有做题数据", schemeId, classId, student.getId());
//                throw new DataSimpleException("学生" + student.getName() + "没有做题数据");
//            }
//            // 注意null
//            int cr = stuExercise.stream().filter(e -> e.getCmpRightCount() != null).mapToInt(Exercise::getCmpRightCount).sum();
//            int ce = stuExercise.stream().filter(e -> e.getCmpErrorCount() != null).mapToInt(Exercise::getCmpErrorCount).sum();
//            int rr = stuExercise.stream().filter(e -> e.getRunRightCount() != null).mapToInt(Exercise::getRunRightCount).sum();
//            int re = stuExercise.stream().filter(e -> e.getRunErrCount() != null).mapToInt(Exercise::getRunErrCount).sum();
//            long at = stuExercise.stream().filter(e -> e.getAccumTime() != null).mapToLong(Exercise::getAccumTime).sum();
////            long pn = stuExercise.stream().filter(e -> e.getExerciseStatus() == 2).count();
//            //TODO 补丁：暂用FirstPastTime代替ExerciseStatus来判断学生题目是否完成
//            long pn = stuExercise.stream().filter(e -> e.getFirstPastTime() != null).count();
//
//            //TODO 取消懒加载，由user和scheme接管  暂不优化，先兼容本学期
//            // 新生成
//            if (scoreTable == null) {
//                scoreTable = new ScoreTable();
//                scoreTable.setSid(student.getId());
//                scoreTable.setCid(classId);
//                scoreTable.setVid(schemeId);
//                scoreTable.setPassNum((int) pn);
//                scoreTable.setCorrectFlag(0);
//                scoreTable.setTotalTime(at);
//                scoreTable.setPracticeProportion(practiceProportion);
//                scoreTable.setProcessProportion(processProportion);
//                needInsert.add(scoreTable);
//            }
//            ScoreTableDto dto = new ScoreTableDto();
//            BeanUtils.copyProperties(scoreTable, dto);
//            BeanUtils.copyProperties(student, dto);
//            dto.setScoreId(scoreTable.getId());
//            dto.setClassName(cla.getName());
//            dto.setCmpRightCount(cr);
//            dto.setCmpErrorCount(ce);
//            dto.setRunRightCount(rr);
//            dto.setRunErrorCount(re);
//            dto.setTotalTime(at);
//            dto.setPassNum(String.valueOf(pn) + '/' + stuExercise.size());
//            dto.setPassNumInt((int) pn);
//            dto.setAllNumInt(stuExercise.size());
//            dto.setManualProgram(scoreTable.getManualProgramScore());
//            dto.setManualPractice(scoreTable.getManualPracticeScore());
//            dtos.add(dto);
//        }

        students.parallelStream().forEach(student -> {
            ScoreTable scoreTable = stuScoreMap.get(student.getId());
            List<Exercise> stuExercise = stuExeMap.get(student.getId());
            if (stuExercise == null || stuExercise.size() <= 0) {
                log.info("作业表{}班级{}学生{}没有做题数据", schemeId, classId, student.getId());
                throw new DataSimpleException("学生" + student.getName() + "没有做题数据");
            }
            // 注意null
            int cr = stuExercise.stream().filter(e -> e.getCmpRightCount() != null).mapToInt(Exercise::getCmpRightCount).sum();
            int ce = stuExercise.stream().filter(e -> e.getCmpErrorCount() != null).mapToInt(Exercise::getCmpErrorCount).sum();
            int rr = stuExercise.stream().filter(e -> e.getRunRightCount() != null).mapToInt(Exercise::getRunRightCount).sum();
            int re = stuExercise.stream().filter(e -> e.getRunErrCount() != null).mapToInt(Exercise::getRunErrCount).sum();
            long at = stuExercise.stream().filter(e -> e.getAccumTime() != null).mapToLong(Exercise::getAccumTime).sum();
//            long pn = stuExercise.stream().filter(e -> e.getExerciseStatus() == 2).count();
            //TODO 补丁：暂用FirstPastTime代替ExerciseStatus来判断学生题目是否完成
            long pn = stuExercise.stream().filter(e -> e.getFirstPastTime() != null).count();

            //TODO 取消懒加载，由user和scheme接管  暂不优化，先兼容本学期
            // 新生成
            if (scoreTable == null) {
                scoreTable = new ScoreTable();
                scoreTable.setSid(student.getId());
                scoreTable.setCid(classId);
                scoreTable.setVid(schemeId);
                scoreTable.setPassNum((int) pn);
                scoreTable.setCorrectFlag(0);
                scoreTable.setTotalTime(at);
                scoreTable.setPracticeProportion(practiceProportion);
                scoreTable.setProcessProportion(processProportion);
                needInsert.add(scoreTable);
            }
            ScoreTableDto dto = new ScoreTableDto();
            BeanUtils.copyProperties(scoreTable, dto);
            BeanUtils.copyProperties(student, dto);
            dto.setScoreId(scoreTable.getId());
            dto.setClassName(cla.getName());
            dto.setCmpRightCount(cr);
            dto.setCmpErrorCount(ce);
            dto.setRunRightCount(rr);
            dto.setRunErrorCount(re);
            dto.setTotalTime(at);
            dto.setPassNum(String.valueOf(pn) + '/' + stuExercise.size());
            dto.setPassNumInt((int) pn);
            dto.setAllNumInt(stuExercise.size());
            dto.setManualProgram(scoreTable.getManualProgramScore());
            dto.setManualPractice(scoreTable.getManualPracticeScore());
            dtos.add(dto);
        });

        // 异步插入
        if (needInsert.size() > 0) {
            ExerciseHelper.SCHEDULED_THREAD_POOL.submit(() -> {
                scoreTableDao.insertAll(needInsert);
            });
        }

        dtos.sort(new SortComparator(ScoreTableDto.class, sortPropertyName, sortRule, "className"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public boolean programScoreCount(Long teacherId, String term, Long courseId, Long schemeId, Long classId) {
        List<Exercise> exercises = exerciseDao.simpleFindList(teacherId, term, courseId, schemeId, null, classId, null);
        if (exercises == null || exercises.size() <= 0) {
            log.info("作业表{}班级{}没有做题数据", schemeId, classId);
            throw new DataSimpleException("该班级没有做题数据");
        }
        // 自动评分
        exerciseService.autoScoreUpdate(exercises, schemeId, classId);
        // 成绩表编程分更新
        autoCountProgram(exercises);
        scoreTableDao.scoreCount(schemeId, classId);
        return true;
    }

    private boolean autoCountProgram(List<Exercise> exercises) {
        Map<Long, List<Exercise>> stuExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getSid));
        Map<String, Object> param = new HashMap<>();
        for (Long sid : stuExeMap.keySet()) {
            List<Exercise> list = stuExeMap.get(sid);
            Exercise exercise = list.get(0);

            param.put(ScoreTableDao.PARAM_SID, exercise.getSid());
            param.put(ScoreTableDao.PARAM_VID, exercise.getVid());
            param.put(ScoreTableDao.PARAM_CID, exercise.getCid());
            List<ScoreTable> scoreTables = scoreTableDao.findByParams(param);
            if (scoreTables.size() < 1) {
                throw new RuntimeException("分数表缺失");
            }
            ScoreTable scoreTable = scoreTables.get(0);

            if (ExerciseHelper.parseIfNull(scoreTable.getManualProgramScore(), 0) != 0) {
                continue;
            }

            // 更新标志
            if (scoreTable.getManualProgramScore() == null) {
                scoreTableDao.updateManualProgramScore(null, sid, exercise.getVid(), exercise.getCid(), 0);
            }

            // 平均分
            float score = Double.valueOf(list.stream().mapToDouble(Exercise::getScore).sum()).floatValue() / list.size();
            if (Math.abs(score - scoreTable.getScore()) < 0.1) {
                continue;
            }
            scoreTableDao.updateProgramScoreByStuSchemeClass(sid, exercise.getVid(), exercise.getCid(), score);
        }
        return true;
    }

    @Override
    public boolean practiceScoreCount(Long teacherId, String term, Long courseId, Long schemeId, Long classId) {
        // TODO
        // 暂时是全部设置成0分
        scoreTableDao.setAutoPracticeScoreToZero(schemeId, classId);
        return true;
    }

    @Override
    public boolean scoreCount(Long teacherId, String term, Long courseId, Long schemeId, Long classId) {
        programScoreCount(teacherId, term, courseId, schemeId, classId);
        practiceScoreCount(teacherId, term, courseId, schemeId, classId);
        scoreTableDao.scoreCount(schemeId, classId);
        return true;
    }

    @Override
    public boolean clearAutoScore(Long teacherId, String term, Long courseId, Long schemeId, Long classId) {
        scoreTableDao.setAutoProgramScoreToZero(schemeId, classId);
        scoreTableDao.setAutoPracticeScoreToZero(schemeId, classId);
//        exerciseDao.setAutoQualityScoreToZero(schemeId, classId);
//        exerciseDao.setAutoProcessScoreToZero(schemeId, classId);
        return true;
    }

    @Override
    public boolean updateProgramScore(Long scoreId, Float score) {
        // 分数表更新
        scoreTableDao.updateProgramScore(scoreId, score);
        // 做题数据更新
        ScoreTable scoreTable = scoreTableDao.find(scoreId);
        Integer proportion = scoreTable.getProcessProportion();
        // 每道做题数据的过程分、质量分都是score
        exerciseDao.updateProcessScoreByVCS(scoreTable.getVid(), scoreTable.getCid(), scoreTable.getSid(), score);
        exerciseDao.updateQualityScoreByVCS(scoreTable.getVid(), scoreTable.getCid(), scoreTable.getSid(), score);
        // 更新每个exercise的得分
        exerciseDao.updateScore(scoreTable.getVid(), scoreTable.getCid(), scoreTable.getSid());
        // 0分就修好标识为null
        if (score == 0f) {
            scoreTableDao.updateManualProgramScoreToNull(scoreId);
            exerciseDao.updateManualProcessScore(scoreTable.getVid(), scoreTable.getCid(), scoreTable.getSid(), ManualStatusConstant.STATUS_NULL);
            exerciseDao.updateManualQualityScore(scoreTable.getVid(), scoreTable.getCid(), scoreTable.getSid(), ManualStatusConstant.STATUS_NULL);
        } else {
            // 能够修改
            exerciseDao.updateManualProcessScore(scoreTable.getVid(), scoreTable.getCid(), scoreTable.getSid(), ManualStatusConstant.STATUS_NON_EDITABLE);
            exerciseDao.updateManualQualityScore(scoreTable.getVid(), scoreTable.getCid(), scoreTable.getSid(), ManualStatusConstant.STATUS_NON_EDITABLE);
        }
        return true;
    }

    @Override
    public boolean updatePracticeScore(Long scoreId, Float score) {
        // 0分就修好标识为null
        if (score == 0f) {
            scoreTableDao.updateManualPracticeScoreToNull(scoreId);
        }
        return scoreTableDao.updatePracticeScore(scoreId, score) > 0;
    }

    @Override
    public boolean updatePracticeProportion(Long schemeId, Long classId, Integer proportion) {
        // TODO
        scoreTableDao.updatePracticeProportion(schemeId, classId, proportion);
        // 自动评分
        List<Exercise> exercises = exerciseDao.simpleFindList(null, null, null, schemeId, null, classId, null);
        if (exercises == null || exercises.size() <= 0) {
            log.info("作业表{}班级{}没有做题数据", schemeId, classId);
            throw new DataSimpleException("该作业表该班级没有做题数据");
        }
        exerciseService.autoScoreUpdate(exercises, schemeId, classId);
        autoCountProgram(exercises);
        scoreTableDao.scoreCount(schemeId, classId);
        return true;
    }

    @Override
    public XSSFWorkbook exportToExcel(Long teacherId, String term, Long courseId, Long schemeId, Long classId) {
//        List<StuScore> list = scoreTableDao.findStuScoreListBySchemeCourseArrange(teacherId, term, courseId, schemeId, classId, null);
        //TODO 暂用FirstPastTime代替ExerciseStatus来判断学生题目是否完成
        List<StuScore> list = scoreTableDao.tempFindStuScoreListBySchemeCourseArrange(teacherId, term, courseId, schemeId, classId, null);

        // TODO passNum
        //获取练习分（即作业分）比重
        Integer practiceProportion = scoreTableDao.getPracticeProportion(teacherId, term, courseId, schemeId, classId);
        //获取过程分壁纸，编程分=n*质量分+(1-n)*过程分
        Integer processProportion = Optional.ofNullable(scoreTableDao.getProcessProportion(teacherId, term, courseId, schemeId, classId)).orElse(30);
        XSSFWorkbook workbook = new XSSFWorkbook();
        String[] headCell = {"序号", "班级", "学号", "姓名", "性别", "编译正确次数", "编译错误次数",
                "运行正确次数", "运行错误次数", "在线时长", "总完成题数",
                "质量分(" + (100 - processProportion) + "%)", "过程分(" + processProportion + "%)",
                "编程分(" + (100 - practiceProportion) + "%)", "作业分(" + practiceProportion + "%)", "综合分"};
        String statement = "初始设置:\n" +
                "1. 编程分 = 质量分 * 70% + 过程分 * 30%\n" +
                "2. 综合分 = 编程分 * 100% + 作业分 * 0%\n" +
                "如果有必要, 请自行调整各项比例, 并在Excel中自行设置公式重新计算.";
        XSSFSheet sheet = workbook.createSheet("成绩表");

        // 设置 前置说明
        CellRangeAddress cellAddresses = new CellRangeAddress(0, 3, 0, headCell.length - 1);
        sheet.addMergedRegion(cellAddresses);
        XSSFCell cell1 = sheet.createRow(0).createCell(0);
        cell1.setCellValue(statement);

        // 设置头
        Row row = sheet.createRow(4);
        Font font = workbook.createFont();
        CellStyle style = workbook.createCellStyle();
        // 居中
        style.setAlignment(HorizontalAlignment.CENTER);
        // 字体加粗
        font.setBold(true);
        for (short i = 0; i < headCell.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(headCell[i]);
            cell.setCellStyle(style);
        }
        for (int i = 0; i < list.size(); i++) {
            row = sheet.createRow(i + 5);
            StuScore stuScore = list.get(i);
            // 序号
            row.createCell((short) 0).setCellValue(i + 1);
            //班级名称
            row.createCell((short) 1).setCellValue(stuScore.getClassName());
            //学号
            row.createCell((short) 2).setCellValue(stuScore.getUsername());
            //姓名
            row.createCell((short) 3).setCellValue(stuScore.getName());
            //性别
            row.createCell((short) 4).setCellValue(stuScore.getSex());
            //编译正确次数
            row.createCell((short) 5).setCellValue(stuScore.getCompRightCount());
            //编译错误次数
            row.createCell((short) 6).setCellValue(stuScore.getCompErrorCount());
            //运行正确次数
            row.createCell((short) 7).setCellValue(stuScore.getRunRightCount());
            //编译错误次数
            row.createCell((short) 8).setCellValue(stuScore.getRunErrorCount());
            // 在线时长
            row.createCell((short) 9).setCellValue(minToHour(stuScore.getTotalTime() / 60));
            //总完成题数
            row.createCell((short) 10).setCellValue(stuScore.getPassNumInt() + "/" + stuScore.getAllNumInt());
            //质量分
            row.createCell((short) 11).setCellValue(ExcelUtil.keepTwoDecimalPlaces((stuScore.getQualityScore()) / (stuScore.getAllNumInt())));
            //过程分
            row.createCell((short) 12).setCellValue(ExcelUtil.keepTwoDecimalPlaces((stuScore.getProcessScore()) / stuScore.getAllNumInt()));
            //编程分
            row.createCell((short) 13).setCellValue(ExcelUtil.keepTwoDecimalPlaces(Optional.ofNullable(stuScore.getProgramScore()).orElse(0f)));
            //作业分
            row.createCell((short) 14).setCellValue(ExcelUtil.keepTwoDecimalPlaces(Optional.ofNullable(stuScore.getPracticeScore()).orElse(0f)));
            //综合分
            row.createCell((short) 15).setCellValue(ExcelUtil.keepTwoDecimalPlaces(stuScore.getScore()));
        }
        return workbook;
    }

    @Override
    public boolean updateProcessProportion(Long schemeId, Long classId, Integer proportion) {
        return scoreTableDao.updateProcessProportion(schemeId, classId, proportion) > 0;
    }

    @Override
    public boolean clearAllScore(Long teacherId, String term, Long courseId, Long schemeId, Long classId) {
        exerciseDao.setAllScoreToZero(schemeId, classId);
        // 设置标识为null在前端就不会显示自动/手动
        scoreTableDao.setAllScoreToZero(schemeId, classId);
        return true;
    }

    @Override
    public Map<String, Object> visualChart(Long schemeId, Long classId) {
        //传参构造 数据 stdPlot
        //平均值mean 标准差stdev 上下限upper lower xy轴xaxis yaxis
        //x轴 分数 y轴 频数
        List<ScoreTable> scoreTables = findByVidAndCid(schemeId, classId);
        if (scoreTables == null || scoreTables.size() <= 0) {
            log.info("作业表{}班级{}没有分数表", schemeId, classId);
            throw new DataSimpleException("该作业表该班没有分数表");
        }
        Map<Float, Long> rec = scoreTables
                .stream()
                .collect(Collectors.groupingBy(ScoreTable::getScore, Collectors.counting()));
        List<Float> scores = rec.keySet().stream().sorted().collect(Collectors.toList());
        ;
        List<Long> values = new ArrayList<>();
        int m = scores.size();
        double sum = 0;
        // 求和
        for (Float score : scores) {
            sum += score;
            values.add(rec.get(score));
        }
        // 求平均值
        double mean = sum / m;
        double dVar = 0;
        // 求方差
        for (Float score : scores) {
            dVar += (score - mean) * (score - mean);
        }
        double standardDeviation = Math.sqrt(dVar / m);

        Map<String, Object> resMap = new HashMap<>();
        resMap.put("xaixs", scores);
        resMap.put("yaixs", values);
        resMap.put("mean", mean);
        resMap.put("standardDeviation", standardDeviation);
        return resMap;
    }

    @Override
    public boolean setProgramToAuto(Long schemeId, Long classId) {
        scoreTableDao.setProgramToAuto(schemeId, classId);
        return true;
    }

    @Override
    public boolean setPracticeToAuto(Long schemeId, Long classId) {
        scoreTableDao.setPracticeToAuto(schemeId, classId);
        return true;
    }

    @Override
    public Integer getPracticeProportion(Long schemeId, Long classId) {
        return scoreTableDao.findPracticeProportion(schemeId, classId);
    }

    @Override
    public Integer getProcessProportion(Long schemeId, Long classId) {
        return scoreTableDao.findProcessProportion(schemeId, classId);
    }

    private String minToHour(Long totalTime) {
        StringBuilder res = new StringBuilder();
        if (totalTime == null) {
            res.append("0分钟");
        } else if (totalTime >= 60) {
            long h = totalTime / 60;
            long m = totalTime % 60;
            res.append(h).append("小时").append(m).append("分钟");
        } else {
            res.append(totalTime).append("分钟");
        }
        return res.toString();
    }

}
