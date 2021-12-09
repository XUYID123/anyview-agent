package com.anyview.exercise.service.impl;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exercise.bo.CommentBo;
import com.anyview.exercise.dto.VisualDto;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.CommonService;
import com.anyview.exercise.service.ExerciseService;
import com.anyview.exercise.service.constant.CommentStatusConstant;
import com.anyview.exercise.service.constant.XmlTagConstant;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.exercise.vo.SchemeCommentVo;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.XmlUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

import static com.anyview.exercise.util.ExerciseHelper.SCHEDULED_THREAD_POOL;
import static com.anyview.exercise.util.ExerciseHelper.parseIfNull;

/**
 * @author wjh
 */
@Slf4j
@Service
public class ExerciseServiceImpl extends BaseServiceImpl<Long, Exercise> implements ExerciseService {

    @Resource
    private ExerciseDao exerciseDao;

    @Override
    @PostConstruct
    public void setBaseDao() {
        this.baseDao = exerciseDao;
    }

    @Resource
    private SchemeDao schemeDao;

    @Resource
    private SchemeContentTableDao schemeContentTableDao;

    @Resource
    private ClassDao classDao;

    @Resource
    private StudentDao studentDao;

    @Resource
    private ScoreTableDao scoreTableDao;

    @Resource
    private QuestionDao questionDao;

    @Resource
    private ClassAndStudentDao classAndStudentDao;

    @Resource
    private CourseArrangeAndSchemeDao courseArrangeAndSchemeDao;

    @Resource
    private CommonService commonService;

    @Override
    public ResultDto<?> updateCommentStatus(Long eId) {
        Exercise exerciseForDb = exerciseDao.find(eId);
        if (exerciseForDb.getCommentStatus() == null) {
            //eId不合法，错误请求
            return ResultDto.buildErrorMessage(ResultCodeEnum.BAG_REQUEST.getCode(), ResultCodeEnum.BAG_REQUEST.getMessage());
        }
        Exercise exercise = new Exercise();
        exercise.setEid(eId);
        //不修改Score、AttitudeScore、PaperScore
        exercise.setScore(null);
        exercise.setAttitudeScore(null);
        exercise.setPaperScore(null);
        //修改状态为已读
        exercise.setCommentStatus(CommentStatusConstant.STUDENT_HAD_READ);
        if (exerciseDao.update(exercise) > 0) {
            return ResultDto.buildSuccessResult();
        }
        return ResultDto.buildErrorMessage(ResultCodeEnum.ERROR.getCode(), ResultCodeEnum.ERROR.getMessage());
    }

    @Override
    public ResultDto<?> saveComment(CommentBo commentBo) {
        Exercise exercise = new Exercise();
        exercise.setEid(commentBo.getEId());
        exercise.setComment(XmlUtil.createXmlString(XmlTagConstant.E_COMMENT, commentBo.getComment()));
        //不修改Score、AttitudeScore、PaperScore
        exercise.setScore(null);
        exercise.setAttitudeScore(null);
        exercise.setPaperScore(null);
        //刚开始设置为学生未读 - 0
        exercise.setCommentStatus(CommentStatusConstant.STUDENT_NO_READ);
        if (exerciseDao.update(exercise) > 0) {
            return ResultDto.buildSuccessResult();
        }
        return ResultDto.buildErrorMessage(ResultCodeEnum.ERROR.getCode(), ResultCodeEnum.ERROR.getMessage());
    }

    @Override
    public ResultDto<List<SchemeCommentVo>> listSchemeCommentNotRead(Integer cId, Integer sId, List<Integer> vIds) {
        List<SchemeCommentVo> list = new ArrayList<>();
        //遍历某班级某学生具有的作业表id
        vIds.forEach(vId -> {
            //查询该vid下有教师批注的id
            List<Exercise> exerciseList = exerciseDao.listExciseWithCommentByCsv(cId, sId, vId, CommentStatusConstant.STUDENT_NO_READ);
            List<Long> eIds = new ArrayList<>();
            exerciseList.forEach(e -> eIds.add(e.getEid()));

            SchemeCommentVo commentVo = new SchemeCommentVo();
            //当前作业表
            commentVo.setVId(vId);
            //当前作业表有新的教师批注的eid
            commentVo.setEIdList(eIds);
            //当前作业表有教师批注的题目数量
            commentVo.setCommentNum(eIds.size());
            list.add(commentVo);
        });
        return ResultDto.buildSuccessData(list);
    }

    @Override
    public ResultDto<String> getCommentByEid(Long eId) {
        Exercise exercise = exerciseDao.find(eId);
        if (exercise == null) {
            return ResultDto.buildSimpleErrorMessage("eId不合法");
        }
        System.out.println(exercise);
        return ResultDto.buildSuccessData(XmlUtil.getContent(exercise.getComment(), XmlTagConstant.E_COMMENT));
    }

    @Override
    public List<Exercise> simpleFindByVPC(Long vid, List<Long> problemIds, List<Long> classIds) {
        HashMap<String, Object> map = new HashMap<>(3);
        map.put("vId", vid);
        map.put("pIds", problemIds);
        map.put("cIds", classIds);
        return exerciseDao.simpleFindByVPC(map);
    }

    @Override
    public List<Exercise> findByVPC(Long vid, Long pid, List<Long> classIds) {
        HashMap<String, Object> map = new HashMap<>(3);
        map.put("vId", vid);
        map.put("pId", pid);
        map.put("cIds", classIds);
        return exerciseDao.findByVPC(map);
    }

    @Override
    public List<Exercise> findByVidAndCid(Long vid, Long cid) {
        HashMap<String, Object> map = new HashMap<>(2);
        map.put("vid", vid);
        map.put("cid", cid);
        return findList(map);
    }

    @Override
    public List<Exercise> findBySVC(Long sid, Long vid, Long cid) {
        HashMap<String, Object> map = new HashMap<>(3);
        map.put("sid", sid);
        map.put("vid", vid);
        map.put("cid", cid);
        return findList(map);
    }

    @Override
    public List<Exercise> findByVP(Long vid, Long pid) {
        HashMap<String, Object> map = new HashMap<>(2);
        map.put("vid", vid);
        map.put("pid", pid);
        return findList(map);
    }

    @Override
    public List<Exercise> findByVidAndCids(Long vid, List<Long> cids) {
        return exerciseDao.findListBySchemeIdAndClassIds(vid, cids, true);
    }

    @Override
    public List<Exercise> findListByVPsCs(Long vid, List<Long> pids, List<Long> cids) {
        return exerciseDao.findListByVPsCs(vid, pids, cids);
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
        Collections.addAll(cids, cid);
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
            params.put("vid", vid);
            params.put("cid", classId);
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
                        List<Exercise> ecList = exerciseMapByPid.getOrDefault(sct.getPid(), null);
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
                    attitudeScore += parseIfNull(exercise.getAttitudeScore(), 0f);
                    pageScore += parseIfNull(exercise.getPaperScore(), 0f);
                    totalTime += parseIfNull(exercise.getAccumTime(), 0L);
                    if (exercise.getExerciseStatus() == 2) {
                        passNum += 1;
                    }
                    cmpRight += parseIfNull(exercise.getCmpRightCount(), 0);
                    cmpError += parseIfNull(exercise.getCmpErrorCount(), 0);
                    runRight += parseIfNull(exercise.getRunRightCount(), 0);
                    runError += parseIfNull(exercise.getRunErrCount(), 0);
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
                if (scoreTable == null || 0 == parseIfNull(scoreTable.getManualAttitudeScore(), 0) || parseIfNull(scoreTable.getManualPaperScore(), 0) == 0) {
                    // 新生成
                    if (scoreTable == null) {
                        scoreTable = new ScoreTable(sid, vid, classId, score, pageScore, attitudeScore,
                                0, passNum, totalTime, 0, teacher.getUsername(),
                                new Date(System.currentTimeMillis()), teacher.getUsername(),
                                new Date(System.currentTimeMillis()), true);
                        scoreTableDao.insert(scoreTable);
                    } else { // 更新
                        // 非手动态度分
                        if (parseIfNull(scoreTable.getManualAttitudeScore(), 0) == 0) {
                            scoreTable.setScore((float) ((attitudeScore * (scoreTable.getProportion() / 100.0))
                                    + (parseIfNull(scoreTable.getPaperScore(), 0f) * ((100 - scoreTable.getProportion()) / 100.0))));
                            scoreTable.setAttitudeScore(attitudeScore);
                        }
                        // 非手动卷面分
                        if (parseIfNull(scoreTable.getManualPaperScore(), 0) == 0) {
                            scoreTable.setScore((float) ((parseIfNull(scoreTable.getAttitudeScore(), 0f) * (scoreTable.getProportion() / 100.0))
                                    + (pageScore * ((100 - scoreTable.getProportion()) / 100.0))));
                            scoreTable.setPaperScore(pageScore);
                        }
                        scoreTable.setTotalTime(totalTime);
                        scoreTable.setPassNum(passNum);
                        // 加入到待更新的数组
                        needUpdate.add(scoreTable);
                    }
                } else if (totalTime != parseIfNull(scoreTable.getTotalTime(), 0L) || parseIfNull(scoreTable.getPassNum(), 0) != passNum) {
                    //其他数据列的更新-如需要
                    scoreTable.setTotalTime(totalTime);
                    scoreTable.setPassNum(passNum);
                    needUpdate.add(scoreTable);
                }
                int paperReadOnly = parseIfNull(scoreTable.getManualPaperScore(), 0) == 1 ? 0 : 1;
                int attitudeReadOnly = parseIfNull(scoreTable.getManualAttitudeScore(), 0) == 1 ? 0 : 1;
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
        attitudeScoreAvg = stuNum == 0 ? 0 : attitudeScoreAvg / stuNum;
        paperScoreAvg = stuNum == 0 ? 0 : paperScoreAvg / stuNum;
        totalTimeAvg = stuNum == 0 ? 0 : totalTimeAvg / stuNum;
        passNumAvg = stuNum == 0 ? 0 : passNumAvg / stuNum;

        SCHEDULED_THREAD_POOL.submit(() -> {
            for (ScoreTable scoreTable : needUpdate) {
                scoreTableDao.update(scoreTable);
            }
        });

        HashMap<String, Object> res = new HashMap<>();
        res.put("attitudeScoreAvg", attitudeScoreAvg);
        res.put("paperScoreAvg", paperScoreAvg);
        res.put("totalTimeAvg", totalTimeAvg);
        res.put("passNumAvg", passNumAvg);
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
            params.put("vid", schemeId);
            params.put("cid", classId);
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
                if (Objects.nonNull(exerciseList) && exerciseList.size() > 0) {
                    Map<Long, List<Exercise>> exerciseMapByPid = exerciseList.stream()
                            .collect(Collectors.groupingBy(Exercise::getPid));
                    // 章节统计
                    List<String> chapters = new ArrayList<>();
                    for (Integer key : sctMapByChapter.keySet()) {
                        List<SchemeContentTable> sctList = sctMapByChapter.get(key);
                        int count = 0;
                        for (SchemeContentTable sct : sctList) {
                            List<Exercise> ecList = exerciseMapByPid.getOrDefault(sct.getPid(), null);
                            if (ecList != null) {
                                count += ecList.stream().filter(e -> e.getExerciseStatus() == 2).count();
                            }
                        }
                        chapters.add(key + "-" + count + "/" + sctList.size());
                    }
                    // 算这个学生的总
                    long totalTime = exerciseList.stream().mapToLong(Exercise::getAccumTime).sum();
                    long passNum = exerciseList.stream().filter(e -> e.getExerciseStatus() == 2).count();
                    double pageScore;
                    double attitudeScore;

                    ScoreTable scoreTable = scoreTableMap.get(sid);

                    if (Objects.nonNull(scoreTable)) {
                        if (parseIfNull(scoreTable.getManualPaperScore(), 0) != 1) {
                            // 自动
                            pageScore = exerciseList.stream().mapToDouble(Exercise::getPaperScore).sum() / questionCount;
                        } else {
                            // 手动
                            pageScore = parseIfNull(scoreTable.getPaperScore(), 0f);
                        }

                        if (parseIfNull(scoreTable.getManualAttitudeScore(), 0) != 1) {
                            // 自动
                            attitudeScore = exerciseList.stream().mapToDouble(Exercise::getAttitudeScore).sum() / questionCount;
                        } else {
                            // 手动
                            attitudeScore = parseIfNull(scoreTable.getAttitudeScore(), 0f);
                        }
                    } else {
                        pageScore = exerciseList.stream().mapToDouble(Exercise::getPaperScore).sum() / questionCount;
                        attitudeScore = exerciseList.stream().mapToDouble(Exercise::getAttitudeScore).sum() / questionCount;
                    }
                    stuScore.setPassNumInt((int) passNum);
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
        attitudeScoreAvg = stuNum == 0 ? 0 : attitudeScoreAvg / stuNum;
        paperScoreAvg = stuNum == 0 ? 0 : paperScoreAvg / stuNum;
        totalTimeAvg = stuNum == 0 ? 0 : totalTimeAvg / stuNum;
        passNumAvg = stuNum == 0 ? 0 : passNumAvg / stuNum;

        Map<String, Object> map = new HashMap<>();
        map.put("attitudeScoreAvg", attitudeScoreAvg);
        map.put("paperScoreAvg", paperScoreAvg);
        map.put("totalTimeAvg", totalTimeAvg);
        map.put("passNumAvg", passNumAvg);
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
            map.put("VID", paramMap.get("schemeId"));
            List<CourseArrangeAndScheme> courseArrangeAndSchemes = courseArrangeAndSchemeDao.findByTidAndVid(map);
            if (courseArrangeAndSchemes.size() <= 0) {
                return ResultDto.buildSimpleErrorMessage("作业表未关联班级，无法批改");
            }

            classIds = courseArrangeAndSchemes.stream().map(CourseArrangeAndScheme::getClassId).collect(Collectors.toList());
        } else {
            // 学校、作业表相关班级
            Long schoolId = (Long) paramMap.get("schoolId");
            classIds = courseArrangeAndSchemeDao.findAllClassIdsBySchemeIdAndSchoolId(schemeId, schoolId);
            if (Objects.isNull(classIds) || classIds.size() <= 0) {
                return ResultDto.buildSimpleErrorMessage("作业表未关联班级，无法批改");
            }
        }
        paramMap.put("classIds", classIds);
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
    public Map<String, Object> problemDataAvg(Long teacherId, Long courseId, Long schemeId, String term, Long problemId, Long classId) {
        List<Exercise> exercises = exerciseDao.simpleFindList(teacherId, term, courseId, schemeId, problemId, null, null);
        if (exercises == null || exercises.size() <= 0) {
            log.info("学期{}教师{}作业表{}班级{}题目{}没有做题数据", term, teacherId, schemeId, classId, problemId);
            throw new DataSimpleException("题目没有做题数据");
        }
        return toCountExercises(exercises);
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
        exerciseDaoParam.put("vId", schemeId);
        exerciseDaoParam.put("pId", problemId);
        exerciseDaoParam.put("cIds", classIds);

        exerciseDaoParam.put("sortPropertyName", param.get("sortPropertyName"));
        exerciseDaoParam.put("sortRule", param.get("sortRule"));
        List<Exercise> exercises = exerciseDao.findByVPC(exerciseDaoParam);

        // 封装
        List<ExerciseDetail> details = new ArrayList<>();
        for (Exercise exercise : exercises) {

            if (search != null && search.length() > 0) {
                if (!exercise.getClassName().contains(search) && !exercise.getUsername().contains(search) && !exercise.getName().contains(search)) {
                    continue;
                }
            }

            // 解析
            commonService.parseXml(exercise);

            ExerciseDetail detail = new ExerciseDetail();
            BeanUtils.copyProperties(exercise, detail);
            // 不能copy的字段
            detail.setStudentId(exercise.getSid());
            detail.setEContent(exercise.getContent());
            detail.setClassName(exercise.getClassName());
            detail.setUsername(exercise.getUsername());
            detail.setName(exercise.getName());
            detail.setSex(exercise.getSex());

            HashMap<String, Object> scoreDaoParam = new HashMap<>();
            scoreDaoParam.put("sid", exercise.getSid());
            scoreDaoParam.put("vid", schemeId);
            scoreDaoParam.put("cid", exercise.getCid());

            List<ScoreTable> scoreTables = scoreTableDao.findByParams(scoreDaoParam);

            if (Objects.nonNull(scoreTables) && scoreTables.size() > 0) {
                if (Objects.nonNull(teacherId)) {
                    //人工评分过则不允许再修改，设0则不可修改
                    ScoreTable scoreTable = scoreTables.get(0);
                    detail.setPageReadOnly(parseIfNull(scoreTable.getManualPaperScore(), 0) == 1 ? 0 : 1);
                    detail.setAttitudeReadOnly(parseIfNull(scoreTable.getManualAttitudeScore(), 0) == 1 ? 0 : 1);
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
            map.put("passNum", schemeDetailDto.getPassNum());
            map.put("compRightAvg", schemeDetailDto.getCompRightAvg());
            map.put("compErrorAvg", schemeDetailDto.getCompErrorAvg());
            map.put("runRightAvg", schemeDetailDto.getRunRightAvg());
            map.put("runErrorAvg", schemeDetailDto.getRunErrorAvg());
            map.put("accumTimeAvg", schemeDetailDto.getAccumTimeAvg());
            map.put("allCompRightAvg", schemeDetailDto.getAllCompRightAvg());
            map.put("allCompErrorAvg", schemeDetailDto.getAllCompErrorAvg());
            map.put("allRunRightAvg", schemeDetailDto.getAllRunRightAvg());
            map.put("allRunErrorAvg", schemeDetailDto.getAllRunErrorAvg());
            map.put("allAccumTimeAvg", schemeDetailDto.getAllAccumTimeAvg());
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
        if (exercises.size() == 0) {
            return null;
        } else {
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

    @Override
    public AnyviewPageInfo<StuExerciseDetail> proExeListByStu(Long stuId, Long classId, Long schemeId, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        Map<String, Object> param = new HashMap<>(4);
        param.put(ExerciseDao.PARAM_SID, stuId);
        param.put(ExerciseDao.PARAM_CID, classId);
        param.put(ExerciseDao.PARAM_VID, schemeId);
        param.put(ExerciseDao.PARAM_SEARCH, search);
        List<StuExerciseDetail> list = exerciseDao.findProExercises(param);
        list.forEach(dto -> {
            // 解析答案、评语
            dto.setEContent(XmlUtil.getText(dto.getEContent()));
            dto.setEComment(XmlUtil.getText(dto.getEComment()));
            // 分数设置为不可修改
            dto.setPagerReadOnly(0);
            dto.setAttitudeReadOnly(0);
        });
        list.sort(new SortComparator(StuExerciseDetail.class, sortPropertyName, sortRule, "chapter"));
        return PageUtil.toPage(list, pageNumber, pageSize);
    }

    @Override
    public SchemeDetailDto proExerciseAvg(Long classId, Long schemeId, Long proId) {
        Map<String, Object> param = new HashMap<>(3);
        param.put(ExerciseDao.PARAM_CID, classId);
        param.put(ExerciseDao.PARAM_VID, schemeId);
        param.put(ExerciseDao.PARAM_PID, proId);
        List<Exercise> all = exerciseDao.findByParams(param);
        // 各种数据的和
        // 全部学生
        int allSize = all.size();
        int crAll = all.stream().mapToInt(Exercise::getCmpRightCount).sum();
        int ceAll = all.stream().mapToInt(Exercise::getCmpErrorCount).sum();
        int rrAll = all.stream().mapToInt(Exercise::getRunRightCount).sum();
        int reAll = all.stream().mapToInt(Exercise::getRunErrCount).sum();
        long atAll = all.stream().mapToLong(Exercise::getAccumTime).sum();
        // 通过学生
        List<Exercise> pass = all.stream().filter(e -> e.getExerciseStatus() == 2).collect(Collectors.toList());
        int passSize = pass.size();
        int crPass = pass.stream().mapToInt(Exercise::getCmpRightCount).sum();
        int cePass = pass.stream().mapToInt(Exercise::getCmpErrorCount).sum();
        int rrPass = pass.stream().mapToInt(Exercise::getRunRightCount).sum();
        int rePass = pass.stream().mapToInt(Exercise::getRunErrCount).sum();
        long atPass = pass.stream().mapToLong(Exercise::getAccumTime).sum();
        // 封装
        SchemeDetailDto dto = new SchemeDetailDto();
        dto.setAllCompRightAvg(crAll * 1f / allSize);
        dto.setAllCompErrorAvg(ceAll * 1f / allSize);
        dto.setAllRunRightAvg(rrAll * 1f / allSize);
        dto.setAllRunErrorAvg(reAll * 1f / allSize);
        dto.setRunErrorAvg(reAll * 1f / allSize);
        dto.setAllAccumTimeAvg(atAll / allSize);
        dto.setCompRightAvg(crPass * 1f / passSize);
        dto.setCompErrorAvg(cePass * 1f / passSize);
        dto.setRunRightAvg(rrPass * 1f / passSize);
        dto.setRunErrorAvg(rePass * 1f / passSize);
        dto.setAccumTimeAvg(atPass / passSize);
        return dto;
    }

    @Override
    public AnyviewPageInfo<StuExerciseDetail> problemDataListOfStudent(Long teacherId, String term, Long courseId, Long schemeId, Long classId, Long studentId, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        List<StuExerciseDetail> dtos = new LinkedList<>();
        List<Question> questions = questionDao.findBySchemeId(schemeId);
        if (questions == null || questions.size() <= 0) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("作业表没有题目");
        }
        questions = questions.stream().filter(q -> search == null || "".equals(search) || search.contains(String.valueOf(q.getChapter())) || q.getName().contains(search) || q.getRemark().contains(search)).collect(Collectors.toList());
        List<Exercise> exercises = exerciseDao.simpleFindList(teacherId, term, courseId, schemeId, null, classId, studentId);
        if (exercises == null || exercises.size() <= 0) {
            log.info("班级{}作业表{}学生{}没有做题数据", classId, schemeId, studentId);
            throw new DataSimpleException("该学生没有做题数据");
        }

        // 只有一个人的数据，不进行自动评分
        // 自动评分在获取班级学生做题情况时已被执行

        Map<Long, Exercise> proExeMap = exercises.stream().collect(Collectors.toMap(Exercise::getPid, e -> e));
        for (Question question : questions) {
            Exercise exercise = proExeMap.get(question.getId());
            if (exercise == null) {
                log.info("班级{}学生{}作业表{}题目{}没有做题数据", classId, studentId, schemeId, question.getId());
                throw new DataSimpleException("该学生部分题目没有做题数据");
            }
            StuExerciseDetail dto = new StuExerciseDetail();
            BeanUtils.copyProperties(exercise, dto);
            dto.setEContent(exercise.getContent() == null ? null : XmlUtil.getContent(exercise.getContent(), "econtent"));
            dto.setEComment(exercise.getComment() == null ? null : XmlUtil.getContent(exercise.getComment(), "ecomment"));
            dto.setErrorOrder(exercise.getErrorOrder());
            // 去掉分数
            dto.setPaperScore(null);
            dto.setAttitudeScore(null);
            // 每道题的分数不可修改
            dto.setPagerReadOnly(0);
            dto.setAttitudeReadOnly(0);
            BeanUtils.copyProperties(question, dto);
            dto.setQuestionId(question.getId());
            dto.setChapter("第" + question.getChapter() + "章");
            dto.setQuestionName(question.getName());
            // 题目简介
            dto.setMemo(question.getRemark());
            // 题目内容
            dto.setPSubject(question.getSubject());
            // 标准答案
            dto.setStdAnswer(null);
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(StuExerciseDetail.class, sortPropertyName, sortRule, "questionName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public Map<String, Object> visualStuDetail(Long schemeId, Long classId, Long studentId) {
        // 题目
        List<Question> questions = questionDao.findBySchemeId(schemeId);
        if (questions == null || questions.size() <= 0) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        Map<Integer, List<Question>> chaProMap = questions.stream().collect(Collectors.groupingBy(Question::getChapter));
        // 班级人数
        int stuNum = classAndStudentDao.howManyStudents(classId);
        // 全部
        List<Exercise> allExercises = exerciseDao.simpleFindList(null, null, null, schemeId, null, classId, null);
        if (allExercises == null || allExercises.size() <= 0) {
            log.info("作业表{}班级{}没有做题数据", schemeId, classId);
            throw new DataSimpleException("该作业表该班级没有做题数据");
        }
        // 个人
        List<Exercise> oneExercises = allExercises.stream().filter(e -> Objects.equals(studentId, e.getSid())).collect(Collectors.toList());
        if (oneExercises.size() <= 0) {
            log.info("作业表{}班级{}学生{}没有做题数据", schemeId, classId, studentId);
            throw new DataSimpleException("该学生没有做题数据");
        }
        Map<Long, List<Exercise>> allProExeMap = allExercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
        Map<Long, Exercise> oneProExeMap = oneExercises.stream().collect(Collectors.toMap(Exercise::getPid, e -> e));
        // 结果
        List<VisualDto<Integer, Integer>> accumNumList = new LinkedList<>();
        List<VisualDto<Integer, Integer>> cmpRightList = new LinkedList<>();
        List<VisualDto<Integer, Integer>> cmpErrorList = new LinkedList<>();
        List<VisualDto<Integer, Integer>> runRightList = new LinkedList<>();
        List<VisualDto<Integer, Integer>> runErrorList = new LinkedList<>();
        List<VisualDto<Integer, Long>> accumTimeList = new LinkedList<>();
        for (Integer chapter : chaProMap.keySet()) {
            List<Question> questionList = chaProMap.get(chapter);
            // 个人o和全班a: 通过p，编译正确cr/错误ce，运行正确rr/错误re，时间at
            int op = 0, ocr = 0, oce = 0, orr = 0, ore = 0, ap = 0, acr = 0, ace = 0, arr = 0, are = 0;
            long oat = 0, aat = 0;
            for (Question question : questionList) {
                // 个人完成
                Exercise exercise = oneProExeMap.get(question.getId());
                if (exercise == null) {
                    log.info("作业表{}班级{}学生{}题目{}没有做题数据", schemeId, classId, studentId, question.getId());
                    throw new DataSimpleException("该学生部分题目没有做题数据");
                }
                // 只统计通过的
                if (exercise.getExerciseStatus() == 2) {
                    op += 1;
                    ocr += ExerciseHelper.parseIfNull(exercise.getCmpRightCount(), 0);
                    oce += ExerciseHelper.parseIfNull(exercise.getCmpErrorCount(), 0);
                    orr += ExerciseHelper.parseIfNull(exercise.getRunRightCount(), 0);
                    ore += ExerciseHelper.parseIfNull(exercise.getRunErrCount(), 0);
                    oat += ExerciseHelper.parseIfNull(exercise.getAccumTime(), 0L);
                }

                // 全班完成
                List<Exercise> exercises = allProExeMap.get(question.getId());
                if (exercises == null || exercises.size() <= 0) {
                    log.info("作业表{}班级{}题目{}没有做题数据", schemeId, studentId, question.getId());
                    throw new DataSimpleException("该班部分题目没有做题数据");
                }
                // 只统计通过的
                exercises = exercises.stream().filter(e -> e.getExerciseStatus() == 2).collect(Collectors.toList());
                ap += exercises.stream().filter(e -> e.getExerciseStatus() == 2).count();
                acr += exercises.stream().filter(e -> e.getCmpRightCount() != null).mapToInt(Exercise::getCmpRightCount).sum();
                ace += exercises.stream().filter(e -> e.getCmpErrorCount() != null).mapToInt(Exercise::getCmpErrorCount).sum();
                arr += exercises.stream().filter(e -> e.getRunRightCount() != null).mapToInt(Exercise::getRunRightCount).sum();
                are += exercises.stream().filter(e -> e.getRunErrCount() != null).mapToInt(Exercise::getRunErrCount).sum();
                aat += exercises.stream().filter(e -> e.getAccumTime() != null).mapToLong(Exercise::getAccumTime).sum();
            }
            String chapterStr = "第" + chapter + "章";
            accumNumList.add(new VisualDto<>(chapter, chapterStr, op, ap / stuNum));
            cmpRightList.add(new VisualDto<>(chapter, chapterStr, ocr, acr / stuNum));
            cmpErrorList.add(new VisualDto<>(chapter, chapterStr, oce, ace / stuNum));
            runRightList.add(new VisualDto<>(chapter, chapterStr, orr, arr / stuNum));
            runErrorList.add(new VisualDto<>(chapter, chapterStr, ore, are / stuNum));
            accumTimeList.add(new VisualDto<>(chapter, chapterStr, oat, aat / stuNum));
        }
        accumNumList.sort(Comparator.comparing(VisualDto::getId));
        cmpRightList.sort(Comparator.comparing(VisualDto::getId));
        cmpErrorList.sort(Comparator.comparing(VisualDto::getId));
        runRightList.sort(Comparator.comparing(VisualDto::getId));
        runErrorList.sort(Comparator.comparing(VisualDto::getId));
        accumTimeList.sort(Comparator.comparing(VisualDto::getId));
        Map<String, Object> res = new HashMap<>();
        res.put("accumNumList", accumNumList);
        res.put("cmpRightList", cmpRightList);
        res.put("cmpErrorList", cmpErrorList);
        res.put("runRightList", runRightList);
        res.put("runErrorList", runErrorList);
        res.put("accumTimeList", accumTimeList);
        return res;
    }

    @Override
    public Map<String, Object> visualStuChapter(Long schemeId, Long classId, Long studentId, Integer chapter) {
        // 题目
        List<Question> questionList = questionDao.findBySchemeId(schemeId);
        if (questionList == null || questionList.size() <= 0) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        // 筛选章节
        List<Question> questions = questionList.stream().filter(q -> Objects.equals(q.getChapter(), chapter)).collect(Collectors.toList());
        // 班级人数
        int stuNum = classAndStudentDao.howManyStudents(classId);
        List<Exercise> allExercises = exerciseDao.simpleFindList(null, null, null, schemeId, null, classId, null);
        if (allExercises == null || allExercises.size() <= 0) {
            log.info("作业表{}班级{}没有做题数据", schemeId, classId);
            throw new DataSimpleException("该作业表该班级没有做题数据");
        }
        List<Exercise> oneExercises = allExercises.stream().filter(e -> Objects.equals(e.getSid(), studentId)).collect(Collectors.toList());
        if (oneExercises.size() <= 0) {
            log.info("作业表{}班级{}学生{}没有做题数据", schemeId, classId, studentId);
            throw new DataSimpleException("该学生没有做题数据");
        }
        Map<Long, List<Exercise>> allProExeMap = allExercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
        Map<Long, Exercise> oneProExeMap = oneExercises.stream().collect(Collectors.toMap(Exercise::getPid, e -> e));

        // 结果
        List<VisualDto<Long, Integer>> cmpRightList = new LinkedList<>();
        List<VisualDto<Long, Integer>> cmpErrorList = new LinkedList<>();
        List<VisualDto<Long, Integer>> runRightList = new LinkedList<>();
        List<VisualDto<Long, Integer>> runErrorList = new LinkedList<>();
        List<VisualDto<Long, Long>> accumTimeList = new LinkedList<>();

        for (Question question : questions) {
            Long id = question.getId();
            // 个人
            Exercise exercise = oneProExeMap.get(id);
            if (exercise == null) {
                log.info("作业表{}班级{}学生{}题目{}", schemeId, classId, studentId, id);
                throw new DataSimpleException("该学生部分题目没有做题数据");
            }

            // 全班
            List<Exercise> exercises = allProExeMap.get(id);
            if (exercises == null || exercises.size() <= 0) {
                log.info("作业表{}班级{}题目{}没有做题数据", schemeId, studentId, id);
                throw new DataSimpleException("该班部分题目没有做题数据");
            }
            exercises = exercises.stream().filter(e -> e.getExerciseStatus() == 2).collect(Collectors.toList());
            int cr = exercises.stream().filter(e -> e.getCmpRightCount() != null).mapToInt(Exercise::getCmpRightCount).sum();
            int ce = exercises.stream().filter(e -> e.getCmpErrorCount() != null).mapToInt(Exercise::getCmpErrorCount).sum();
            int rr = exercises.stream().filter(e -> e.getRunRightCount() != null).mapToInt(Exercise::getRunRightCount).sum();
            int re = exercises.stream().filter(e -> e.getRunErrCount() != null).mapToInt(Exercise::getRunErrCount).sum();
            long at = exercises.stream().filter(e -> e.getAccumTime() != null).mapToLong(Exercise::getAccumTime).sum();

            cmpRightList.add(new VisualDto<>(id, question.getName(), ExerciseHelper.parseIfNull(exercise.getCmpRightCount(), 0), cr / stuNum));
            cmpErrorList.add(new VisualDto<>(id, question.getName(), ExerciseHelper.parseIfNull(exercise.getCmpErrorCount(), 0), ce / stuNum));
            runRightList.add(new VisualDto<>(id, question.getName(), ExerciseHelper.parseIfNull(exercise.getRunRightCount(), 0), rr / stuNum));
            runErrorList.add(new VisualDto<>(id, question.getName(), ExerciseHelper.parseIfNull(exercise.getRunErrCount(), 0), re / stuNum));
            accumTimeList.add(new VisualDto<>(id, question.getName(), ExerciseHelper.parseIfNull(exercise.getAccumTime(), 0L), at / stuNum));
        }
        cmpRightList.sort(Comparator.comparing(VisualDto::getId));
        cmpErrorList.sort(Comparator.comparing(VisualDto::getId));
        runRightList.sort(Comparator.comparing(VisualDto::getId));
        runErrorList.sort(Comparator.comparing(VisualDto::getId));
        accumTimeList.sort(Comparator.comparing(VisualDto::getId));
        Map<String, Object> res = new HashMap<>(5);
        res.put("cmpRightList", cmpRightList);
        res.put("cmpErrorList", cmpErrorList);
        res.put("runRightList", runRightList);
        res.put("runErrorList", runErrorList);
        res.put("accumTimeList", accumTimeList);
        return res;
    }
}
