package com.anyview.exercise.service.impl;

import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.CommonService;
import com.anyview.exercise.service.ExerciseService;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.exercise.util.PageUtil;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

import static com.anyview.exercise.util.ExerciseHelper.*;

@Service
public class ExerciseServiceImpl extends BaseServiceImpl<Long, Exercise> implements ExerciseService {

    @Autowired
    private ExerciseDao exerciseDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = exerciseDao;
    }

    @Autowired
    private SchemeDao schemeDao;

    @Autowired
    private SchemeContentTableDao schemeContentTableDao;

    @Autowired
    private ClassDao classDao;

    @Autowired
    private StudentDao studentDao;

    @Autowired
    private ScoreTableDao scoreTableDao;

    @Autowired
    private CourseArrangeAndSchemeDao courseArrangeAndSchemeDao;
    
    @Autowired
    private CommonService commonService;

    @Override
    public  List<Exercise> simpleFindByVPC(Long vid, List<Long> problemIds, List<Long> classIds){
        HashMap<String,Object> map = new HashMap();
        map.put("vId",vid);
        map.put("pIds",problemIds);
        map.put("cIds",classIds);
        return exerciseDao.simpleFindByVPC(map);
    }

    @Override
    public List<Exercise> findByVPC(Long vid, Long pid, List<Long> classIds){
        HashMap<String,Object> map = new HashMap<>();
        map.put("vId",vid);
        map.put("pId",pid);
        map.put("cIds",classIds);
        return exerciseDao.findByVPC(map);
    }

    @Override
    public List<Exercise> findByVidAndCid(Long vid, Long cid) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("vid",vid);
        map.put("cid",cid);
        return findList(map);
    }

    @Override
    public List<Exercise> findBySVC(Long sid, Long vid, Long cid) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("sid",sid);
        map.put("vid",vid);
        map.put("cid",cid);
        return findList(map);
    }

    @Override
    public List<Exercise> findByVP(Long vid, Long pid) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("vid",vid);
        map.put("pid",pid);
        return findList(map);
    }

    @Override
    public List<Exercise> findByVidAndCids(Long vid, List<Long> cids) {
        return exerciseDao.findListBySchemeIdAndClassIds(vid,cids,true);
    }

    @Override
    public List<Exercise> findListByVPsCs(Long vid, List<Long> pids, List<Long> cids) {
        return exerciseDao.findListByVPsCs(vid,pids,cids);
    }

    @Override
    public Map<String, Object> handleExercise(Teacher teacher, Long vid, Long[] cid) {
        // 作业表及内容，题目
        Scheme scheme = schemeDao.find(vid);
        List<SchemeContentTable> schemeContentTableList = schemeContentTableDao.findByVidClean(vid);
        if (schemeContentTableList == null || schemeContentTableList.size() <= 0) {
            throw new DataSimpleException("该作业表没有题目");
        }
        // 根据章节分组
        Map<Integer, List<SchemeContentTable>> sctMapByChapter = commonService.sctListGroupByChapter(schemeContentTableList);
        // 多个班
        ArrayList<Long> cids = new ArrayList<>(cid.length);
        Collections.addAll(cids,cid);
        List<ClassEntity> classEntityList = classDao.findListByIds(cids);
        // 需要被更新的scoreTable
        List<ScoreTable> needUpdate = new ArrayList<>();
        // 返回给前端的学生完成情况的对象
        List<StuScore> stuScores = new ArrayList<>();
        // 默认态度分占30%
        Integer proportion = 30;

        // 选中班级所有人的 平均态度分、平均卷面分、平均在线时长、平均已完成题数
        float attitudeScoreAvg = 0, paperScoreAvg = 0;
        int totalTimeAvg = 0, passNumAvg = 0;

        int stuNum = 0;

        // 13994ms
        for (ClassEntity classEntity : classEntityList) {
            Long classId = classEntity.getId();
            // 获取当前班级的所有学生
            List<Student> students = studentDao.findByClassId(classId);
            // 获取当前班级的所有学生的做题情况
            Map<Long, List<Exercise>> exercisesMap = findByVidAndCid(vid, classId).stream()
                                                                    .collect(Collectors.groupingBy(Exercise::getSid));
            // 获取当前班级的所有学生的分数表
            HashMap<String, Object> params = new HashMap<>();
            params.put("vid",vid);
            params.put("cid",classId);
            Map<Long, ScoreTable> scoreTableMap = scoreTableDao.findByParams(params)
                                                               .stream()
                                                               // 根据学生id分组
                                                               .collect(Collectors.toMap(ScoreTable::getSid, s -> s));

            for (Student stu : students) {
                stuNum++;
                Long sid = stu.getId();
                // 学生总成绩表
                ScoreTable scoreTable = scoreTableMap.getOrDefault(sid, null);
                List<Exercise> exerciseList = exercisesMap.get(sid);
                // 没有做题数据（可能是历史学期的作业表，添加了新的学生）
                if (exerciseList == null || exerciseList.size() <= 0) {
                    StuScore stuScore = new StuScore();
                    stuScore.setSid(sid);
                    stuScore.setVid(vid);
                    stuScore.setCid(classId);
                    stuScore.setClassName(classEntity.getName());
                    stuScore.setUsername(stu.getUsername());
                    stuScore.setName(stu.getName());
                    stuScore.setSex(stu.getSex());
                    // 按理说，没有数据应该也没有分数表？
                    if (scoreTable != null) {
                        stuScore.setScore(scoreTable.getScore());
                        stuScore.setPageScore(scoreTable.getPaperScore());
                        stuScore.setAttitudeScore(scoreTable.getAttitudeScore());
                        stuScore.setPassNumInt(scoreTable.getPassNum());
                    }
                    stuScore.setAllNumInt(schemeContentTableList.size());
                    stuScores.add(stuScore);
                    continue;
                }
                Map<Long, List<Exercise>> exerciseMapByPid = exerciseList.stream()
                                                                         .collect(Collectors.groupingBy(Exercise::getPid));
                // 章节统计
                List<String> chapters = new ArrayList<>();
                for (Integer key : sctMapByChapter.keySet()) {
                    List<SchemeContentTable> sctList = sctMapByChapter.get(key);
                    int count = 0;
                    for (SchemeContentTable sct : sctList) {
                        List<Exercise> ecList = exerciseMapByPid.getOrDefault(sct.getPid(),null);
                        if (ecList != null) {
                            count += ecList.stream().filter(e -> e.getExerciseStatus() == 2).count();
                        }
                    }
                    chapters.add(key + "-" + count + "/" + sctList.size());
                }
                // 算这个学生的分数
                float attitudeScore = 0, pageScore = 0, score;
                int cmpRight = 0, cmpError = 0, runRight = 0, runError = 0;
                int passNum = 0;
                long totalTime = 0L;
                Long size = scheme.getQuestionCount();
                for (Exercise exercise : exerciseList) {
                    attitudeScore += parseIfNull(exercise.getAttitudeScore(),0f);
                    pageScore += parseIfNull(exercise.getPaperScore(),0f);
                    totalTime += parseIfNull(exercise.getAccumTime(),0L);
                    if (exercise.getExerciseStatus() == 2) {
                        passNum += 1;
                    }
                    cmpRight += parseIfNull(exercise.getCmpRightCount(),0);
                    cmpError += parseIfNull(exercise.getCmpErrorCount(),0);
                    runRight += parseIfNull(exercise.getRunRightCount(),0);
                    runError += parseIfNull(exercise.getRunErrCount(),0);
                }
                attitudeScore /= size;
                pageScore /= size;

                // 所有人的总数
                attitudeScoreAvg += attitudeScore;
                paperScoreAvg += pageScore;
                totalTimeAvg += totalTime;
                passNumAvg += passNum;

                score = (float) (pageScore * ((100 - proportion) / 100.0) + attitudeScore * (proportion / 100.0));
                // 当scoreTable为空/非手动评分 计算平均值 否则直接使用scoreTable返回
                if (scoreTable == null || 0 == parseIfNull(scoreTable.getManualAttitudeScore(),0) || parseIfNull(scoreTable.getManualPaperScore(),0) == 0) {
                    // 新生成
                    if (scoreTable == null) {
                        scoreTable = new ScoreTable(sid, vid, classId, score, pageScore, attitudeScore,
                                0, passNum, totalTime, 0, teacher.getUsername(),
                                new Date(System.currentTimeMillis()), teacher.getUsername(),
                                new Date(System.currentTimeMillis()), true);
                        scoreTableDao.insert(scoreTable);
                    } else { // 更新
                        // 非手动态度分
                        if (parseIfNull(scoreTable.getManualAttitudeScore(),0) == 0) {
                            scoreTable.setScore((float) ((attitudeScore * (scoreTable.getProportion() / 100.0))
                                    + (parseIfNull(scoreTable.getPaperScore(),0f) * ((100 - scoreTable.getProportion()) / 100.0))));
                            scoreTable.setAttitudeScore(attitudeScore);
                        }
                        // 非手动卷面分
                        if (parseIfNull(scoreTable.getManualPaperScore(),0) == 0) {
                            scoreTable.setScore((float) ((parseIfNull(scoreTable.getAttitudeScore(),0f) * (scoreTable.getProportion() / 100.0))
                                    + (pageScore * ((100 - scoreTable.getProportion()) / 100.0))));
                            scoreTable.setPaperScore(pageScore);
                        }
                        scoreTable.setTotalTime(totalTime);
                        scoreTable.setPassNum(passNum);
                        // 加入到待更新的数组
                        needUpdate.add(scoreTable);
                    }
                } else if (totalTime != parseIfNull(scoreTable.getTotalTime(),0L) || parseIfNull(scoreTable.getPassNum(),0) != passNum) {
                    //其他数据列的更新-如需要
                    scoreTable.setTotalTime(totalTime);
                    scoreTable.setPassNum(passNum);
                    needUpdate.add(scoreTable);
                }
                int paperReadOnly = parseIfNull(scoreTable.getManualPaperScore(),0) == 1 ? 0 : 1;
                int attitudeReadOnly = parseIfNull(scoreTable.getManualAttitudeScore(),0) == 1 ? 0 : 1;
                StuScore stuScore = new StuScore(sid, vid, classId, classEntity.getName(), stu.getUsername(), stu.getName(), stu.getSex(), scoreTable.getScore(),
                        scoreTable.getPaperScore(), scoreTable.getAttitudeScore(), scoreTable.getPassNum() + "/" + exerciseList.size(),
                        scoreTable.getTotalTime(), cmpRight, cmpError, runRight, runError, chapters, paperReadOnly, attitudeReadOnly);
                stuScore.setPassNumInt(scoreTable.getPassNum());
                stuScore.setAllNumInt(exerciseList.size());
                stuScores.add(stuScore);
                proportion = scoreTable.getProportion();
            }
        }

        // 平均值
        attitudeScoreAvg = stuNum == 0 ? 0 : attitudeScoreAvg/stuNum;
        paperScoreAvg = stuNum == 0 ? 0 : paperScoreAvg/stuNum;
        totalTimeAvg = stuNum == 0 ? 0 : totalTimeAvg/stuNum;
        passNumAvg = stuNum == 0 ? 0 : passNumAvg/stuNum;

        SCHEDULED_THREAD_POOL.submit(()-> {
            for (ScoreTable scoreTable : needUpdate) {
                scoreTableDao.update(scoreTable);
            }
        });

        HashMap<String, Object> res = new HashMap<>();
        res.put("attitudeScoreAvg",attitudeScoreAvg);
        res.put("paperScoreAvg",paperScoreAvg);
        res.put("totalTimeAvg",totalTimeAvg);
        res.put("passNumAvg",passNumAvg);
        res.put("stuScores", stuScores);
        res.put("proportion", proportion);
        return res;
    }

    @Override
    public Map<String, Object> handleExercise(Long schemeId, Long[] cids) {
        // 转换cids
        List<Long> classIds = new ArrayList<>(cids.length);
        Collections.addAll(classIds, cids);
        List<ClassEntity> classEntityList = classDao.findListByIds(classIds);
        // 获取作业表内容
        List<SchemeContentTable> schemeContentTableList = schemeContentTableDao.findByVidClean(schemeId);
        int questionCount = schemeContentTableList.size();
        // 根据章节分组
        Map<Integer, List<SchemeContentTable>> sctMapByChapter = commonService.sctListGroupByChapter(schemeContentTableList);
        // 返回给前端的学生完成情况的对象
        List<StuScore> stuScores = new LinkedList<>();
        // 默认态度分占30%
        Integer proportion = 30;

        // 选中班级所有人的 平均态度分、平均卷面分、平均在线时长、平均已完成题数
        float attitudeScoreAvg = 0, paperScoreAvg = 0;
        int totalTimeAvg = 0, passNumAvg = 0;

        int stuNum = 0;

        for (ClassEntity classEntity : classEntityList) {
            Long classId = classEntity.getId();
            // 获取当前班级的所有学生
            List<Student> students = studentDao.findByClassId(classId);
            // 获取当前班级的所有学生的做题情况
            Map<Long, List<Exercise>> exercisesMap = findByVidAndCid(schemeId, classId).stream()
                                                                                  .collect(Collectors.groupingBy(Exercise::getSid));
            // 获取当前班级的所有学生的分数表
            HashMap<String, Object> params = new HashMap<>();
            params.put("vid",schemeId);
            params.put("cid",classId);
            Map<Long, ScoreTable> scoreTableMap = scoreTableDao.findByParams(params)
                                                               .stream()
                                                               // 根据学生id分组
                                                               .collect(Collectors.toMap(ScoreTable::getSid, s -> s));

            stuNum += students.size();


            for (Student stu : students) {

                Long sid = stu.getId();

                StuScore stuScore = new StuScore();
                stuScore.setSid(sid);
                stuScore.setVid(schemeId);
                stuScore.setCid(classId);
                stuScore.setClassName(classEntity.getName());
                stuScore.setUsername(stu.getUsername());
                stuScore.setName(stu.getName());
                stuScore.setSex(stu.getSex());

                List<Exercise> exerciseList = exercisesMap.get(sid);
                // 可能没有做题数据（可能是历史学期的作业表，添加了新的学生）
                if (Objects.nonNull(exerciseList) && exerciseList.size() > 0)  {
                    Map<Long, List<Exercise>> exerciseMapByPid = exerciseList.stream()
                                                                             .collect(Collectors.groupingBy(Exercise::getPid));
                    // 章节统计
                    List<String> chapters = new ArrayList<>();
                    for (Integer key : sctMapByChapter.keySet()) {
                        List<SchemeContentTable> sctList = sctMapByChapter.get(key);
                        int count = 0;
                        for (SchemeContentTable sct : sctList) {
                            List<Exercise> ecList = exerciseMapByPid.getOrDefault(sct.getPid(),null);
                            if (ecList != null) {
                                count += ecList.stream().filter(e -> e.getExerciseStatus() == 2).count();
                            }
                        }
                        chapters.add(key + "-" + count + "/" + sctList.size());
                    }
                    // 算这个学生的总
                    long totalTime = exerciseList.stream().mapToLong(Exercise::getAccumTime).sum();
                    Long passNum = exerciseList.stream().filter(e -> e.getExerciseStatus() == 2).count();
                    double pageScore;
                    double attitudeScore;

                    ScoreTable scoreTable = scoreTableMap.get(sid);

                    if (Objects.nonNull(scoreTable)) {
                        if (parseIfNull(scoreTable.getManualPaperScore(),0) != 1) {
                            // 自动
                            pageScore = exerciseList.stream().mapToDouble(Exercise::getPaperScore).sum() / questionCount;
                        } else {
                            // 手动
                            pageScore = parseIfNull(scoreTable.getPaperScore(),0f);
                        }

                        if (parseIfNull(scoreTable.getManualAttitudeScore(),0) != 1) {
                            // 自动
                            attitudeScore = exerciseList.stream().mapToDouble(Exercise::getAttitudeScore).sum() / questionCount;
                        } else {
                            // 手动
                            attitudeScore = parseIfNull(scoreTable.getAttitudeScore(),0f);
                        }
                    } else {
                        pageScore = exerciseList.stream().mapToDouble(Exercise::getPaperScore).sum() / questionCount;
                        attitudeScore = exerciseList.stream().mapToDouble(Exercise::getAttitudeScore).sum() / questionCount;
                    }
                    stuScore.setPassNumInt(passNum.intValue());
                    stuScore.setAllNumInt(questionCount);
                    stuScore.setPassNum(passNum + "/" + questionCount);
                    stuScore.setTotalTime(totalTime);
                    stuScore.setPageScore((float) pageScore);
                    stuScore.setAttitudeScore((float) attitudeScore);
                    stuScore.setChapters(chapters);
                    // 只读
                    stuScore.setPageReadOnly(0);
                    stuScore.setAttitudeReadOnly(0);
                    stuScores.add(stuScore);

                    paperScoreAvg += pageScore;
                    attitudeScoreAvg += attitudeScore;
                    totalTimeAvg += totalTime;
                    passNumAvg += passNum;
                }
            }
        }

        // 平均值
        attitudeScoreAvg = stuNum == 0 ? 0 : attitudeScoreAvg/stuNum;
        paperScoreAvg = stuNum == 0 ? 0 : paperScoreAvg/stuNum;
        totalTimeAvg = stuNum == 0 ? 0 : totalTimeAvg/stuNum;
        passNumAvg = stuNum == 0 ? 0 : passNumAvg/stuNum;

        Map<String, Object> map = new HashMap<>();
        map.put("attitudeScoreAvg",attitudeScoreAvg);
        map.put("paperScoreAvg",paperScoreAvg);
        map.put("totalTimeAvg",totalTimeAvg);
        map.put("passNumAvg",passNumAvg);
        map.put("stuScores", stuScores);
        map.put("proportion", proportion);

        return map;
    }

    @Override
    public ResultDto<?> getSchemeDetail(HashMap<String, Object> paramMap, Integer pageNumber, Integer pageSize) {
        // 根据作业表获取题目信息
        Long schemeId = (Long) paramMap.get("schemeId");
        List<SchemeContentTable> schemeContentTableList = schemeContentTableDao.findByVidClean(schemeId);
        if (schemeContentTableList == null || schemeContentTableList.size() <= 0) {
            return ResultDto.buildSimpleErrorMessage("作业表未添加题目，无法查看");
        }

        Long teacherId = (Long) paramMap.get("teacherId");

        // 权限判断
        List<Long> classIds;
        if (Objects.nonNull(teacherId)) {
            // 教师课程相关班级
            Map<String, Object> map = new HashMap<>();
            map.put("TID", teacherId);
            map.put("VID",paramMap.get("schemeId"));
            List<CourseArrangeAndScheme> courseArrangeAndSchemes = courseArrangeAndSchemeDao.findByTidAndVid(map);
            if (courseArrangeAndSchemes.size() <= 0) {
                return ResultDto.buildSimpleErrorMessage("作业表未关联班级，无法批改");
            }

            classIds = courseArrangeAndSchemes.stream().map(CourseArrangeAndScheme::getClassId).collect(Collectors.toList());
        } else {
            // 学校、作业表相关班级
            Long schoolId = (Long) paramMap.get("schoolId");
            classIds = courseArrangeAndSchemeDao.findAllClassIdsBySchemeIdAndSchoolId(schemeId,schoolId);
            if (Objects.isNull(classIds) || classIds.size() <= 0) {
                return ResultDto.buildSimpleErrorMessage("作业表未关联班级，无法批改");
            }
        }
        paramMap.put("classIds",classIds);
        paramMap.putIfAbsent("sortPropertyName", "pid");

        List<SchemeDetailDto> dtos = exerciseDao.getAvgDateOrderByProblemId(paramMap);

        if (Objects.isNull(dtos) || dtos.size() <= 0) {
            return ResultDto.buildSimpleErrorMessage("没有做题数据，无法批改");
        }

        // 分页
        AnyviewPageInfo<SchemeDetailDto> pageInfo = PageUtil.toPage(dtos, pageNumber, pageSize);

        return ResultDto.buildSuccessData(pageInfo);
    }

    @Override
    public Map<String, Object> toCountExercises(List<Exercise> exercises) {
        HashMap<String, Object> resMap = new HashMap<>();
        // 通过
        List<Exercise> passExercises = exercises.stream().filter(e -> e.getExerciseStatus() == 2).collect(Collectors.toList());
        int passNum = passExercises.size();
        resMap.put("passNum", passNum);
        resMap.put("compRightAvg", passNum == 0 ? 0 : passExercises.stream().mapToInt(Exercise::getCmpRightCount).sum() * 1f / passNum);
        resMap.put("compErrorAvg", passNum == 0 ? 0 : passExercises.stream().mapToInt(Exercise::getCmpErrorCount).sum() * 1f / passNum);
        resMap.put("runRightAvg", passNum == 0 ? 0 : passExercises.stream().mapToInt(Exercise::getRunRightCount).sum() * 1f / passNum);
        resMap.put("runErrorAvg", passNum == 0 ? 0 : passExercises.stream().mapToInt(Exercise::getRunErrCount).sum() * 1f / passNum);
        resMap.put("accumTimeAvg", passNum == 0 ? 0 : passExercises.stream().mapToLong(Exercise::getAccumTime).sum() / passNum);
        // 总的
        int allSize = exercises.size();
        resMap.put("passNum", passNum);
        resMap.put("allCompRightAvg", passNum == 0 ? 0 : exercises.stream().mapToInt(Exercise::getCmpRightCount).sum() * 1f / allSize);
        resMap.put("allCompErrorAvg", passNum == 0 ? 0 : exercises.stream().mapToInt(Exercise::getCmpErrorCount).sum() * 1f / allSize);
        resMap.put("allRunRightAvg", passNum == 0 ? 0 : exercises.stream().mapToInt(Exercise::getRunRightCount).sum() * 1f / allSize);
        resMap.put("allRunErrorAvg", passNum == 0 ? 0 : exercises.stream().mapToInt(Exercise::getRunErrCount).sum() * 1f / allSize);
        resMap.put("allAccumTimeAvg", passNum == 0 ? 0 : exercises.stream().mapToLong(Exercise::getAccumTime).sum() / allSize);

        return resMap;
    }

    @Override
    public AnyviewPageInfo<ExerciseDetail> getProblemDetail(Map<String, Object> param, Integer pageNumber, Integer pageSize) {
        Long teacherId = (Long) param.get("teacherId");
        Long schemeId = (Long) param.get("schemeId");
        Long problemId = (Long) param.get("problemId");
        String search = (String) param.get("search");
        List<Long> classIds = (List<Long>) param.get("classIds");

        // 获取做题数据
        HashMap<String, Object> exerciseDaoParam = new HashMap<>();
        exerciseDaoParam.put("vId",schemeId);
        exerciseDaoParam.put("pId",problemId);
        exerciseDaoParam.put("cIds",classIds);

        exerciseDaoParam.put("sortPropertyName",param.get("sortPropertyName"));
        exerciseDaoParam.put("sortRule",param.get("sortRule"));
        List<Exercise> exercises = exerciseDao.findByVPC(exerciseDaoParam);

        // 封装
        List<ExerciseDetail>  details = new ArrayList<>();
        for (Exercise exercise : exercises) {

            if (search != null && search.length() > 0) {
                if (!exercise.getClassName().contains(search) && !exercise.getUsername().contains(search) && !exercise.getName().contains(search)) {
                    continue;
                }
            }

            // 解析
            commonService.parseXml(exercise);

            ExerciseDetail detail = new ExerciseDetail();
            BeanUtils.copyProperties(exercise,detail);
            // 不能copy的字段
            detail.setStudentId(exercise.getSid());
            detail.setEContent(exercise.getContent());
            detail.setClassName(exercise.getClassName());
            detail.setUsername(exercise.getUsername());
            detail.setName(exercise.getName());
            detail.setSex(exercise.getSex());

            HashMap<String, Object> scoreDaoParam = new HashMap<>();
            scoreDaoParam.put("sid",exercise.getSid());
            scoreDaoParam.put("vid",schemeId);
            scoreDaoParam.put("cid",exercise.getCid());

            List<ScoreTable> scoreTables = scoreTableDao.findByParams(scoreDaoParam);

            if (Objects.nonNull(scoreTables) && scoreTables.size() > 0) {
                if (Objects.nonNull(teacherId)) {
                    //人工评分过则不允许再修改，设0则不可修改
                    ScoreTable scoreTable = scoreTables.get(0);
                    detail.setPageReadOnly(parseIfNull(scoreTable.getManualPaperScore(),0)==1 ? 0 : 1);
                    detail.setAttitudeReadOnly(parseIfNull(scoreTable.getManualAttitudeScore(),0)==1 ? 0 : 1);
                } else {
                    detail.setPageReadOnly(0);
                    detail.setAttitudeReadOnly(0);
                }
            } else {
                detail.setPageReadOnly(0);
                detail.setAttitudeReadOnly(0);
            }
            details.add(detail);
        }

        // 分页
        return PageUtil.toPage(details, pageNumber, pageSize);
    }

    @Override
    public Map<String, Object> getAvgDateOrderByProblemId(Map<String, Object> param) {
        param.putIfAbsent("sortPropertyName", "pid");
        List<SchemeDetailDto> list = exerciseDao.getAvgDateOrderByProblemId(param);
        if (Objects.nonNull(list) && list.size() > 0) {
            SchemeDetailDto schemeDetailDto = list.get(0);
            HashMap<String, Object> map = new HashMap<>();
            map.put("passNum",schemeDetailDto.getPassNum());
            map.put("compRightAvg",schemeDetailDto.getCompRightAvg());
            map.put("compErrorAvg",schemeDetailDto.getCompErrorAvg());
            map.put("runRightAvg",schemeDetailDto.getRunRightAvg());
            map.put("runErrorAvg",schemeDetailDto.getRunErrorAvg());
            map.put("accumTimeAvg",schemeDetailDto.getAccumTimeAvg());
            map.put("allCompRightAvg",schemeDetailDto.getAllCompRightAvg());
            map.put("allCompErrorAvg",schemeDetailDto.getAllCompErrorAvg());
            map.put("allRunRightAvg",schemeDetailDto.getAllRunRightAvg());
            map.put("allRunErrorAvg",schemeDetailDto.getAllRunErrorAvg());
            map.put("allAccumTimeAvg",schemeDetailDto.getAllAccumTimeAvg());
            return map;
        } else {
            return null;
        }
    }

    @Override
    public List<Exercise> getExListByPC(Long cId, Long pId) {
        Map<String, Object> params = new HashMap<>();
        params.put("useEnabled", true);
        params.put("exerciseStatus", SchemeEnum.statusEnum.start);
        params.put("cid", cId);
        params.put("pid", pId);
        return exerciseDao.findByParams(params);
    }

    @Override
    public Exercise getExercise(Long pId, Long vId, Long sId) {
        Map<String, Object> params = new HashMap<>();
        params.put("pid", pId);
        params.put("vid", vId);
        params.put("sid", sId);
        List<Exercise> exercises = exerciseDao.findByParams(params);
        if (exercises.size()==0){
            return null;
        }else {
            return exercises.get(0);
        }
    }

    @Override
    public List<Exercise> getExListByPId(Long pId) {
        Map<String, Object> params = new HashMap<>();
        params.put("pid", pId);
        return exerciseDao.findByParams(params);
    }

    @Override
    public List<Exercise> getExListByCVP(Long cId, Long vId, Long pId) {
        Map<String, Object> params = new HashMap<>();
        params.put("cid", cId);
        params.put("vid", vId);
        params.put("pid", pId);
        return exerciseDao.findByParams(params);
    }
}
