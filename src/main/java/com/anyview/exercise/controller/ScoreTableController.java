package com.anyview.exercise.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.anyview.dto.ResultDto;
import com.anyview.dto.StuScore;
import com.anyview.entity.*;
import com.anyview.exercise.service.*;
import com.anyview.exercise.utils.ExcelUtil;
import com.anyview.exercise.utils.ExerciseHelper;
import com.anyview.utils.JwtUtil;
import org.apache.poi.hssf.usermodel.*;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

import static com.anyview.exercise.utils.ExerciseHelper.*;

/**
 * @author xql
 * @description 综合评分
 */
@RestController
@RequestMapping("/scoreTable")
public class ScoreTableController {

    @Autowired
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;

    @Autowired
    private ClassService classService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private ScoreTableService scoreTableService;

    @Autowired
    private SchemeContentTableService schemeContentTableService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private ClassAndStudentService classAndStudentService;

    @Autowired
    private TeacherService teacherService;

    /**
     * 耗时任务的进度 key是随机值以支持并发
     */
    public static final Map<String, Object> process = new HashMap<>();

    /**
     * 综合评分首页的选择项
     * @param token
     * @param term 指定学期，null：当前学期；   "全部学期"：当前和历史全部学期
     * @return
     */
    @GetMapping("/list")
    public ResultDto<Map<String,Object>> list(@RequestHeader("token") String token, String term) {
        Long teacherId = JwtUtil.getCurrentUser(token).getId();
        List<CourseArrangeAndScheme> courseArrangeAndWorkingTables;
        // 查出于当前教师相关的所有课程安排
        if (CourseArrangeAndSchemeService.ALL_TERM.equals(term)) {
            courseArrangeAndWorkingTables = courseArrangeAndSchemeService.findByTid(teacherId,null);
        } else {
            // 空，当前学期
            if (Objects.isNull(term) || "".equals(term)) {
                term = ExerciseHelper.getCurrentTerm();
            }
            courseArrangeAndWorkingTables = courseArrangeAndSchemeService.findByTid(teacherId,term);
        }
        //班级-课程表 map
        Map<Long, List<CourseArrangeAndScheme>> classAndArranges = courseArrangeAndWorkingTables
                .stream()
                // 根据教室classId分组
                .collect(Collectors.groupingBy(CourseArrangeAndScheme::getClassId));
        List<ClassEntity> classes = classService.findListByCids(new ArrayList<>(classAndArranges.keySet()));

        Map<Long, List<Course>> classAndCourses = new HashMap<>();
        Map<Long, Map<Long, List<Scheme>>> courseAndSchemes = new HashMap<>();
        for (ClassEntity entity : classes) {
            //只有班级id和name
            Long classId = entity.getId();
            List<CourseArrangeAndScheme> list = classAndArranges.get(classId);
            classAndCourses.put(classId, list.stream().map(CourseArrangeAndScheme::getCourse).distinct().collect(Collectors.toList()));
            //存在不同班级相同课程但拥有不同作业表 因此 课程-作业表map需要有班级标识
            //课程-作业表 map
            courseAndSchemes.put(classId, list.stream().map(CourseArrangeAndScheme::getScheme).distinct().collect(Collectors.groupingBy(Scheme::getCourseId)));
        }
        HashMap<String, Object> resMap = new HashMap<>();
        resMap.put("classes", JSON.toJSONString(classes));
        resMap.put("classAndCourses",JSON.toJSONString(classAndCourses, SerializerFeature.DisableCircularReferenceDetect));
        resMap.put("courseAndSchemes",JSON.toJSONString(courseAndSchemes, SerializerFeature.DisableCircularReferenceDetect));
        return ResultDto.buildSuccessData(resMap);
    }


    /**
     * @description 一键计算态度/卷面分
     * @param vid
     * @param cid
     * @param type 1-态度分 2-卷面分
     * @param seed 随机值作为进度map的key
     * @return
     */
    @PostMapping("/fastCount")
    public ResultDto<?> fastCount(Long vid, Long cid, Integer type, String seed){
        process.put(seed, 2);
        //根据作业表和班级查找exercise，并按题目ID划分   13832ms
        List<Exercise> exercises = exerciseService.findByVidAndCid(vid, cid);
        Map<Long, List<Exercise>> problemAndExercises = exercises
                .stream()
                // 分组
                .collect(Collectors.groupingBy(Exercise::getPid));
        process.put(seed, 8);

        //存放需要更新态度/卷面分的exercise
        List<Exercise> needUpdate = new ArrayList<>();
        for (Map.Entry<Long, List<Exercise>> entry : problemAndExercises.entrySet()) {
            //编译正确
            int comLow = Integer.MAX_VALUE, comHigh = Integer.MIN_VALUE,
                    //所有运行正确
                    runRLow = Integer.MAX_VALUE, runRHigh = Integer.MIN_VALUE,
                    //通过运行正确
                    runLow = Integer.MAX_VALUE, runHigh = Integer.MIN_VALUE,
                    //未通过运行错误
                    runNLow = Integer.MAX_VALUE, runNHigh = Integer.MIN_VALUE;
            long totalTime = Long.MIN_VALUE ;
            //通过时间
            long passTimeLow = System.currentTimeMillis(), passTimeHigh = 946656000000L;
            // 计算各项最高和最低值以计算态度/卷面分
            for (Exercise exercise : entry.getValue()) {
                comLow = Math.min(parseIfNull(exercise.getCmpRightCount(),0), comLow);
                comHigh = Math.max(parseIfNull(exercise.getCmpRightCount(),0), comHigh);
                runRLow = Math.min(parseIfNull(exercise.getRunRightCount(),0), runRLow);
                runRHigh = Math.max(parseIfNull(exercise.getRunRightCount(),0), runRHigh);
                totalTime = Math.max(parseIfNull(exercise.getAccumTime(),0L), totalTime);
                passTimeLow = Math.min(
                        exercise.getFirstPastTime() == null ? passTimeLow:exercise.getFirstPastTime().getTime(),
                        passTimeLow);
                passTimeHigh = Math.max(
                        exercise.getFirstPastTime() == null ? passTimeHigh :exercise.getFirstPastTime().getTime(),
                        passTimeHigh);
                // 通过
                if (exercise.getExerciseStatus() == 2) {
                    runLow = Math.min(parseIfNull(exercise.getRunErrCount(),0), runLow);
                    runHigh = Math.max(parseIfNull(exercise.getRunErrCount(),0), runHigh);
                } else {    // 未通过
                    runNLow = Math.min(parseIfNull(exercise.getRunErrCount(),0), runNLow);
                    runNHigh = Math.max(parseIfNull(exercise.getRunErrCount(),0), runNHigh);
                }
            }
            //计算态度/卷面分
            for (Exercise exercise : entry.getValue()) {
                // 态度分且未人工评分
                if (type == 1 && (exercise.getManualAttitudeScore() == null || exercise.getManualAttitudeScore() == 0)) {
                    float attitudeScore;
                    int C0 = parseIfNull(exercise.getCmpRightCount(),0);
                    int R0 = parseIfNull(exercise.getRunRightCount(),0);
                    long T0 = exercise.getFirstPastTime() == null ? System.currentTimeMillis() : exercise.getFirstPastTime().getTime();
                    // 未通过的态度分计算规则
                    if (exercise.getExerciseStatus() != 2) {
                        double c = comHigh == 0 ? 0: C0/(comHigh*1.0);
                        double r = runRHigh == 0 ? 0: R0/(runRHigh*1.0);
                        double t = totalTime == 0 ? 0: parseIfNull(exercise.getAccumTime(),0L)/(totalTime*1.0);
                        attitudeScore = (float) ((c+r+t)/3.0 * 49);
                    } else {  // 已通过的态度分计算规则
                        double c = comHigh==comLow ? 0 : (comHigh-C0) / ((comHigh-comLow)* 1.0);
                        double r = runRHigh==runRLow ? 0 : (runRHigh-R0) / ((runRHigh-runRLow) * 1.0);
                        double t = passTimeHigh==passTimeLow ? 0 : (passTimeHigh-T0) / ((passTimeHigh-passTimeLow) * 1.0);
                        float comScore = (float) (c * 50.0 + 50);
                        float runScore = (float) (r * 50.0 + 50);
                        float timeScore = (float) ((t / 60000) * 50.0 + 50);
                        attitudeScore = (comScore + runScore + timeScore) / 3;
                    }
                    if (parseIfNull(exercise.getAttitudeScore(),0f) != attitudeScore) {
                        exercise.setAttitudeScore(attitudeScore);
                        needUpdate.add(exercise);
                    }
                    // 卷面分且未人工评分
                } else if (type == 2 && (exercise.getManualPaperScore() == null || exercise.getManualPaperScore() == 0)) {
                    float pageScore;
                    int R0 = parseIfNull(exercise.getRunErrCount(),0);
                    // 未通过的卷面分计算规则
                    if (exercise.getExerciseStatus() != 2) {
                        pageScore = runNHigh == 0 ? 0 :  (float) ((R0/runNHigh) * 59);
                    } else { // 已通过的卷面分计算规则
                        double r = runHigh == runLow ? 0 : ((runHigh-R0)*40) / ((runHigh-runLow) * 1.0);
                        pageScore = (float) (r + 60);
                    }
                    if (parseIfNull(exercise.getPaperScore(),0f) != pageScore) {
                        exercise.setPaperScore(pageScore);
                        needUpdate.add(exercise);
                    }
                }
            }
        }
        //耗时长的更新操作,记录进度process用于前端进度条显示 14952ms
        double size = needUpdate.size() * 1.0;
        int count = 0;
        for (Exercise exercise : needUpdate) {
            exerciseService.update(exercise);
            process.put(seed, (int) ((++count / size) * 100));
        }
        process.remove(seed);
        return ResultDto.buildSuccessMessage("ok");
    }


    /**
     * @description 一键计算进度查询
     * @param seed 唯一键 想要查询进度的键
     * @return
     */
    @GetMapping("/countProcess")
    public ResultDto<?> countProcess(String seed){
        return ResultDto.buildSuccessData((Integer) process.get(seed));
    }


    /**
     * @description 手动评分
     * @param sid
     * @param vid
     * @param cid
     * @param score 分数
     * @param type 卷面分-1、态度分-2
     * @return
     */
    @PostMapping("/updateScore")
    public ResultDto<ScoreTable> updateScore(Long sid, Long vid, Long cid, Float score, Integer type) {
        ScoreTable scoreTable = scoreTableService.findBySVC(sid, vid, cid);
        if (type == 1) {
            // 卷面分
            scoreTable.setPaperScore(score);
            // 手动
            scoreTable.setManualPaperScore(1);
        } else { // 态度分
            scoreTable.setAttitudeScore(score);
            scoreTable.setManualAttitudeScore(1);
        }
        scoreTable.setScore(
                (parseIfNull(scoreTable.getAttitudeScore(),0f) * parseIfNull(scoreTable.getProportion(),0)/100)
                + (parseIfNull(scoreTable.getPaperScore(),0f)*(100-scoreTable.getProportion())/100));
        scoreTableService.update(scoreTable);

        return ResultDto.buildSuccessData(scoreTable);
    }


    /**
     * @description 更新/计算综合分
     * @param vid
     * @param cid
     * @param proportion 态度分比例
     * @return
     */
    @PostMapping("/countScore")
    public ResultDto<List<StuScore>> countScore(Long vid, Long cid, Integer proportion) {
        // 对应的作业表  有几道题
        int totalNum = schemeContentTableService.getCountByVid(vid);
        String className = classService.find(cid).getName();
        // 作业表-班级对应的  所有分数表
        List<ScoreTable> scoreTables = scoreTableService.findByVidAndCid(vid, cid);
        // 作业表-班级对应  所有学生的做题数据  13378ms
        List<Exercise> exercises = exerciseService.findByVidAndCid(vid, cid);
        //返回的学生列表数据
        List<StuScore> stuScores = new ArrayList<>();
        //需要更新的scoreTable
        List<ScoreTable> needUpdate = new ArrayList<>();
        for (ScoreTable scoreTable : scoreTables) {
            scoreTable.setProportion(proportion);
            float score = (float) (parseIfNull(scoreTable.getAttitudeScore(),0f)*(proportion/100.0) + parseIfNull(scoreTable.getPaperScore(),0f)*((100-proportion)/100.0));
            scoreTable.setScore(score);
            needUpdate.add(scoreTable);
            stuScores.add(generateStuScore(scoreTable, exercises, vid, cid, className, totalNum));
        }

        ExerciseHelper.SCHEDULED_THREAD_POOL.submit(() -> {
            for (ScoreTable scoreTable : needUpdate) {
                scoreTableService.update(scoreTable);
            }
        });
        return ResultDto.buildSuccessData(stuScores);
    }

    /**
     * 创建StuScore
     * @param scoreTable
     * @param exercises
     * @param vid
     * @param cid
     * @param className
     * @param totalNum
     * @return
     */
    private StuScore generateStuScore(ScoreTable scoreTable, List<Exercise> exercises,
                                      Long vid, Long cid, String className, Integer totalNum){
        Map<Long, List<Exercise>> stuAndExercises = exercises
                .stream()
                .collect(Collectors.groupingBy(Exercise::getSid));
        Long sid = scoreTable.getSid();
        int compRightCount = 0, compErrorCount = 0, runRightCount = 0, runErrorCount = 0;
        for (Exercise exercise : stuAndExercises.get(sid)){
            compRightCount += parseIfNull(exercise.getCmpRightCount(),0);
            compErrorCount += parseIfNull(exercise.getCmpErrorCount(),0);
            runRightCount += parseIfNull(exercise.getRunRightCount(),0);
            runErrorCount += parseIfNull(exercise.getRunErrCount(),0);
        }
        Student student = studentService.simpleFind(sid);
        int paperReadOnly = parseIfNull(scoreTable.getManualPaperScore(),0) == 1 ? 0 : 1;
        int attitudeReadOnly = parseIfNull(scoreTable.getManualAttitudeScore(),0) == 1 ? 0 : 1;
        return new StuScore(student.getId(),vid,cid,className,student.getUsername(),student.getName(),student.getSex(),
                scoreTable.getScore(),scoreTable.getPaperScore(),scoreTable.getAttitudeScore(),scoreTable.getPassNum()+"/"+totalNum,
                scoreTable.getTotalTime(),compRightCount,compErrorCount,runRightCount,runErrorCount,null,paperReadOnly,attitudeReadOnly);
    }


    /**
     * @description 清空分数
     * @param vid
     * @param cid
     * @param type 1-清空自动计算 2-清空所有
     * @param seed 随机值作为进度map的key
     * @return
     */
    @PostMapping("/clearScore")
    public ResultDto<List<StuScore>> clearScore(Long vid, Long cid, Integer type, String seed) {
        int totalNum = schemeContentTableService.getCountByVid(vid);
        String className = classService.find(cid).getName();
        process.put(seed, 2);
        //根据作业表vid和班级cid查找exercise和scoreTable   13393ms
        List<Exercise> exercises = exerciseService.findByVidAndCid(vid, cid);
        process.put(seed, 8);
        List<ScoreTable> scoreTables = scoreTableService.findByVidAndCid(vid, cid);
        process.put(seed, 10);
        //返回的学生列表数据
        List<StuScore> stuScores = new ArrayList<>();
        //存放需要更新态度/卷面分的exercise
        List<Exercise> needUpdateExercise = new ArrayList<>();
        HashSet<ScoreTable> needUpdateScore = new HashSet<>();
        // 19389ms
        // 仅清空自动计算
        if (type == 1) {
            for (ScoreTable scoreTable : scoreTables) {
                int manualPaperScore = parseIfNull(scoreTable.getManualPaperScore(),0);
                int manualAttitudeScore = parseIfNull(scoreTable.getManualAttitudeScore(),0);
                float paperScore = parseIfNull(scoreTable.getPaperScore(),0f);
                float attitudeScore = parseIfNull(scoreTable.getAttitudeScore(),0f);
                float score = parseIfNull(scoreTable.getScore(),0f);
                int pro = parseIfNull(scoreTable.getProportion(),0);
                if (manualPaperScore == 0 && (paperScore != 0 || score != 0)) {
                    scoreTable.setPaperScore(0F);
                    scoreTable.setScore((float) (attitudeScore*(pro/100.0)));
                    needUpdateScore.add(scoreTable);
                }
                if (manualAttitudeScore == 0 && (attitudeScore != 0 || score != 0)) {
                    scoreTable.setAttitudeScore(0F);
                    scoreTable.setScore((float) (paperScore*((100-pro)/100.0)));
                    needUpdateScore.add(scoreTable);
                }
                stuScores.add(generateStuScore(scoreTable, exercises, vid, cid, className, totalNum));
            }
            for (Exercise exercise : exercises) {
                int manualPaperScore = parseIfNull(exercise.getManualPaperScore(),0);
                Integer manualAttitudeScore = parseIfNull(exercise.getManualAttitudeScore(),0);
                Float paperScore = parseIfNull(exercise.getPaperScore(),0f);
                Float attitudeScore = parseIfNull(exercise.getAttitudeScore(),0f);
                if (manualPaperScore == 0 && paperScore != 0){
                    exercise.setPaperScore(0F);
                    needUpdateExercise.add(exercise);
                }
                if (manualAttitudeScore == 0 && attitudeScore != 0){
                    exercise.setAttitudeScore(0F);
                    needUpdateExercise.add(exercise);
                }
            }
        } else { // 清空所有
            for (ScoreTable scoreTable : scoreTables){
                scoreTable.setManualAttitudeScore(0);
                scoreTable.setManualPaperScore(0);
                scoreTable.setAttitudeScore(0F);
                scoreTable.setPaperScore(0F);
                scoreTable.setScore(0F);
                needUpdateScore.add(scoreTable);
                stuScores.add(generateStuScore(scoreTable, exercises, vid, cid, className, totalNum));
            }
            needUpdateExercise.addAll(
                    exercises.stream()
                             .filter(e -> (e.getAttitudeScore()!=null && e.getAttitudeScore()!=0) || (e.getManualAttitudeScore() != null && e.getManualAttitudeScore() != 0) || (e.getPaperScore() != null && e.getPaperScore() != 0) || (e.getManualPaperScore() != null && e.getManualPaperScore() != 0))
                             // peek：对这个流对象里的某些属性进行批量处理。对需要更新的某些属性设为0
                             .peek(e -> { e.setManualAttitudeScore(0); e.setManualPaperScore(0); e.setAttitudeScore(0F); e.setPaperScore(0F); })
                             .collect(Collectors.toList())
            );
        }
        process.put(seed, 15);
        //耗时长的更新操作,记录进度process用于前端进度条显示
        double size = needUpdateExercise.size() + needUpdateScore.size() * 1.0;
        if (size == 0) {
            process.put(seed, 100);
        } else {
            int count = 0;
            for (ScoreTable scoreTable : needUpdateScore) {
                scoreTableService.update(scoreTable);
                process.put(seed, (int) ((++count / size) * 100));
            }
            for (Exercise exercise : needUpdateExercise) {
                exerciseService.update(exercise);
                process.put(seed, (int) ((++count / size) * 100));
            }
        }
        process.remove(seed);
        return ResultDto.buildSuccessData(stuScores);
    }

    /**
     * 导出学生成绩
     * @param token 请求头
     * @param vid 作业表id
     * @param cid 合班班级id
     * @param response 利用输出流导出Excel
     * @throws IOException
     */
    @GetMapping("/exportToExcel")
    public void exportToExcel(@RequestHeader("token") String token, Long vid, Long[] cid, HttpServletResponse response) throws IOException {
        Long teacherId = JwtUtil.getCurrentUser(token).getId();
        Teacher teacher = teacherService.find(teacherId);
        Map<String, Object> resMap = exerciseService.handleExercise(teacher, vid, cid);
        List<StuScore> stuScores = (List<StuScore>) resMap.get("stuScores");
        Integer proportion = (Integer) resMap.get("proportion");
        String[] headCell = {"序号","班级","学号","姓名","性别","编译正确次数","编译错误次数","运行正确次数","运行错误次数","在线时长","总完成题数","态度分("+proportion+"%)","卷面分("+(100-proportion)+"%)","综合分"};
        HSSFWorkbook workbook = new HSSFWorkbook();
        HSSFSheet sheet = workbook.createSheet("成绩表");
        Row row = sheet.createRow(0);
        Font font = workbook.createFont();
        CellStyle style = workbook.createCellStyle();
        // 居中
        style.setAlignment(HorizontalAlignment.CENTER);
        // 设置字体大小
        font.setFontHeightInPoints((short) 0);
        // 字体加粗
        font.setBold(true);
        for (short i = 0; i < headCell.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(headCell[i]);
            cell.setCellStyle(style);
        }
        for (int i = 0; i < stuScores.size(); i++) {
            row = sheet.createRow(i + 1);
            StuScore stuScore = stuScores.get(i);
            // 第四步，创建单元格，并设置值
            row.createCell((short) 0).setCellValue(i + 1);
            row.createCell((short) 1).setCellValue(stuScore.getClassName());
            row.createCell((short) 2).setCellValue(stuScore.getUsername());
            row.createCell((short) 3).setCellValue(stuScore.getName());
            row.createCell((short) 4).setCellValue(stuScore.getSex());
            row.createCell((short) 5).setCellValue(stuScore.getCompRightCount());
            row.createCell((short) 6).setCellValue(stuScore.getCompErrorCount());
            row.createCell((short) 7).setCellValue(stuScore.getRunRightCount());
            row.createCell((short) 8).setCellValue(stuScore.getRunErrorCount());
            // 秒 - 分钟 - 小时
            row.createCell((short) 9).setCellValue(minToHour(stuScore.getTotalTime()/60));
            row.createCell((short) 10).setCellValue(stuScore.getPassNum());
            row.createCell((short) 11).setCellValue(ExcelUtil.keepTwoDecimalPlaces(stuScore.getAttitudeScore()));
            row.createCell((short) 12).setCellValue(ExcelUtil.keepTwoDecimalPlaces(stuScore.getPageScore()));
            row.createCell((short) 13).setCellValue(ExcelUtil.keepTwoDecimalPlaces(stuScore.getScore()));
        }
        String fileName = createFileName();
        response.setContentType("application/octet-stream");
        response.setHeader("Content-disposition", "attachment;filename=" + fileName);
        response.flushBuffer();
        ServletOutputStream outputStream = response.getOutputStream();
        workbook.write(outputStream);
        outputStream.flush();
        outputStream.close();
        workbook.close();
    }

    // 将分钟转为小时
    private String minToHour(Long totalTime) {
        StringBuilder res = new StringBuilder();
        if (totalTime == null) {
            res.append("0分钟");
        } else if(totalTime >= 60) {
            long h = totalTime / 60;
            long m = totalTime % 60;
            res.append(h).append("小时").append(m).append("分钟");
        }else{
            res.append(totalTime).append("分钟");
        }
        return res.toString();
    }

    /**
     * @description 生成班级成绩正态分布图
     * @param vid
     * @param cid
     * @return
     */
    @GetMapping("/visualChart")
    public ResultDto<Map<String,Object>> visualChart(Long vid, Long cid){
        //传参构造 数据 stdPlot
        //平均值mean 标准差stdev 上下限upper lower xy轴xaxis yaxis
        //x轴 分数 y轴 频数
        List<ScoreTable> scoreTables = scoreTableService.findByVidAndCid(vid, cid);
        Map<Float, Long> rec = scoreTables
                .stream()
                .collect(Collectors.groupingBy(ScoreTable::getScore, Collectors.counting()));
        List<Float> scores = rec.keySet().stream().sorted().collect(Collectors.toList());;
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

        HashMap<String, Object> resMap = new HashMap<>();
        resMap.put("xaixs", scores);
        resMap.put("yaixs", values);
        resMap.put("mean", mean);
        resMap.put("standardDeviation", standardDeviation);
        return ResultDto.buildSuccessData(resMap);
    }

    // 自动生成文件名
    public synchronized String createFileName() {
        java.util.Date dt = new java.util.Date(System.currentTimeMillis());
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String fileName = fmt.format(dt);
        fileName = fileName + ".xls";
        return fileName;
    }

}
