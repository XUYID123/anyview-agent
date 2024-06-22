package com.anyview.exercise.service.impl;

import com.alibaba.excel.util.CollectionUtils;
import com.alibaba.fastjson.JSON;
import com.anyview.constants.RedisKeys;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exercise.bo.CommentBo;
import com.anyview.exercise.constants.RedisConstants;
import com.anyview.exercise.dto.visual.QueRecentHotDetailDto;
import com.anyview.exercise.dto.visual.StuRecentHotDetailDto;
import com.anyview.exercise.entity.ExerciseComplexity;
import com.anyview.exercise.entity.ExerciseScoringCriteria;
import com.anyview.exercise.dao.ExerciseComplexityDao;
import com.anyview.exercise.dto.VisualDto;
import com.anyview.exercise.entity.StuOperationInfo;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.CommonService;
import com.anyview.exercise.service.ExerciseService;
import com.anyview.exercise.service.score.AutoScore;
import com.anyview.exercise.service.constant.CommentStatusConstant;
import com.anyview.exercise.service.constant.XmlTagConstant;
import com.anyview.exercise.service.score.ExerciseGrader2;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.RedisUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import com.anyview.utils.XmlUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.anyview.exercise.util.ExerciseHelper.SCHEDULED_THREAD_POOL;
import static com.anyview.exercise.util.ExerciseHelper.parseIfNull;

/**
 * @author wjh
 */
@Slf4j
@Service
@Transactional // 添加事务支持，加快更新速度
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
    private ExerciseComplexityDao exerciseComplexityDao;

    @Resource
    private CommonService commonService;

    @Resource
    private LabQuestionDao labQuestionDao;

    private static final String XML_TAG_EXERCISE_CONTENT = "econtent";

    private static final String XML_TAG_EXERCISE_COMMENT = "ecomment";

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
        exercise.setProcessScore(null);
        exercise.setQualityScore(null);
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
        exercise.setProcessScore(null);
        exercise.setQualityScore(null);
        //刚开始设置为学生未读 - 0
        exercise.setCommentStatus(CommentStatusConstant.STUDENT_NO_READ);
        if (exerciseDao.update(exercise) > 0) {
            return ResultDto.buildSuccessMessage("保存成功");
        }
        return ResultDto.buildErrorMessage(ResultCodeEnum.ERROR.getCode(), ResultCodeEnum.ERROR.getMessage());
    }

    @Override
    public Map<String, Object> toCountExercises(List<Exercise> exercises) {
        HashMap<String, Object> resMap = new HashMap<>();
        if (exercises == null || exercises.size() <= 0) {
            resMap.put("passNum", 0);
            resMap.put("compRightAvg", 0.0);
            resMap.put("compErrorAvg", 0.0);
            resMap.put("runRightAvg", 0.0);
            resMap.put("runErrorAvg", 0.0);
            resMap.put("accumTimeAvg", 0.0);

            resMap.put("allCompRightAvg", 0.0);
            resMap.put("allCompErrorAvg", 0.0);
            resMap.put("allRunRightAvg", 0.0);
            resMap.put("allRunErrorAvg", 0.0);
            resMap.put("allAccumTimeAvg", 0.0);
            return resMap;
        }
        // 通过
        List<Exercise> passExercises = exercises.stream().filter(e -> e.getExerciseStatus() == 2).collect(Collectors.toList());
        int passNum = passExercises.size();
        resMap.put("passNum", passNum);
        resMap.put("compRightAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getCmpRightCount() != null).mapToInt(Exercise::getCmpRightCount).sum() * 1f / passNum);
        resMap.put("compErrorAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getCmpErrorCount() != null).mapToInt(Exercise::getCmpErrorCount).sum() * 1f / passNum);
        resMap.put("runRightAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getRunRightCount() != null).mapToInt(Exercise::getRunRightCount).sum() * 1f / passNum);
        resMap.put("runErrorAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getRunErrCount() != null).mapToInt(Exercise::getRunErrCount).sum() * 1f / passNum);
        resMap.put("accumTimeAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getAccumTime() != null).mapToLong(Exercise::getAccumTime).sum() / passNum);
        // 总的
        int allSize = exercises.size();
        resMap.put("allCompRightAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getCmpRightCount() != null).mapToInt(Exercise::getCmpRightCount).sum() * 1f / allSize);
        resMap.put("allCompErrorAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getCmpErrorCount() != null).mapToInt(Exercise::getCmpErrorCount).sum() * 1f / allSize);
        resMap.put("allRunRightAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getRunRightCount() != null).mapToInt(Exercise::getRunRightCount).sum() * 1f / allSize);
        resMap.put("allRunErrorAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getRunErrCount() != null).mapToInt(Exercise::getRunErrCount).sum() * 1f / allSize);
        resMap.put("allAccumTimeAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getAccumTime() != null).mapToLong(Exercise::getAccumTime).sum() / allSize);

        return resMap;
    }

    @Override
    public List<Exercise> getExListByPC(Long cId, Long pId) {
        Map<String, Object> params = new HashMap<>(4);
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
    public AnyviewPageInfo<SchemeDetailDto> problemDataListOfHomework(Long teacherId, Long courseId, Long schemeId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        List<SchemeDetailDto> dtos = new LinkedList<>();
        // 全部题目
        List<Question> questions = questionDao.findListBySchemeId(schemeId, null);
        if (questions == null || questions.size() <= 0) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        questions = questions
                .stream()
                // 筛选
                .filter(q -> search == null || "".equals(search) || q.getName().contains(search) || q.getRemark().contains(search))
                .collect(Collectors.toList());
        List<ClassEntity> classEntityList = classDao.findListByHomeworkArrange(term, teacherId, courseId, schemeId);
        List<Exercise> exercises = new LinkedList<>();
        for (ClassEntity classEntity: classEntityList) {
            exercises.addAll(exerciseDao.findSimpleListBySCVP(null,classEntity.getId(),schemeId,null));
        }
        if (exercises.size() <= 0) {
            log.info("{}教师{}课程{}作业表{}没有做题数据", term, teacherId, courseId, schemeId);
            throw new DataSimpleException("该作业表没有生成做题数据");
        }
        Map<Long, List<Exercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
        for (Question question : questions) {
            List<Exercise> exerciseList = proExeMap.get(question.getId());
            if (exerciseList == null || exerciseList.size() <= 0) {
                log.info("{}教师{}课程{}作业表{}题目{}没有做题数据", term, teacherId, courseId, schemeId, question.getId());
                continue;
            }
            long passNum = exerciseList.stream().filter(e -> e.getExerciseStatus() == 2).count();
            int cr = exerciseList.stream().mapToInt(Exercise::getCmpRightCount).sum();
            int ce = exerciseList.stream().mapToInt(Exercise::getCmpErrorCount).sum();
            int rr = exerciseList.stream().mapToInt(Exercise::getRunRightCount).sum();
            int re = exerciseList.stream().mapToInt(Exercise::getRunErrCount).sum();
            long at = exerciseList.stream().mapToLong(Exercise::getAccumTime).sum();
            SchemeDetailDto dto = new SchemeDetailDto();
            dto.setPID(question.getId());
            dto.setVPName(question.getName());
            dto.setSubject(question.getRemark());
            dto.setDifficulty(question.getDifficulty());
            dto.setPassNum((int) passNum);
            dto.setCompRightAvg(cr * 1f / exerciseList.size());
            dto.setCompErrorAvg(ce * 1f / exerciseList.size());
            dto.setRunRightAvg(rr * 1f / exerciseList.size());
            dto.setRunErrorAvg(re * 1f / exerciseList.size());
            dto.setAccumTimeAvg(at / exerciseList.size());
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(SchemeDetailDto.class, sortPropertyName, sortRule, "VPName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public Map<String, Object> problemDataAvg(Long teacherId, Long courseId, Long schemeId, String term, Long problemId, Long classId) {
        List<Exercise> exercises = exerciseDao.simpleFindList(teacherId, term, courseId, schemeId, problemId, null, null);
        if (exercises == null || exercises.size() <= 0) {
            log.info("学期{}教师{}作业表{}班级{}题目{}没有做题数据", term, teacherId, schemeId, classId, problemId);
        }
        return toCountExercises(exercises);
    }

    @Override
    public AnyviewPageInfo<ExerciseDetail> studentDataListOfProblem(Long teacherId, Long courseId, Long schemeId, Long problemId, Long classId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        if (classId == null) {
            throw new DataSimpleException("未选班级");
        }
        List<Student> students = studentDao.findByClassId(classId);
        if (students == null || students.size() <= 0) {
            log.info("班级{}没有学生", classId);
            throw new DataSimpleException("该班级没有学生");
        }
        List<Exercise> exercises = exerciseDao.simpleFindList(teacherId, term, courseId, schemeId, problemId, classId, null);
        if (exercises == null || exercises.size() <= 0) {
            log.info("学期{}教师{}作业表{}班级{}题目{}没有做题数据", term, teacherId, schemeId, classId, problemId);
            throw new DataSimpleException("该题目没有数据");
        }
        // 对这道题进行自动评分
        autoScoreUpdate(exercises, schemeId, classId);
        Map<Long, Student> studentMap = students.stream()
                // 筛选
                .filter(s -> search == null || "".equals(search) || (s.getUsername().contains(search) || s.getName().contains(search)))
                .collect(Collectors.toMap(Student::getId, s -> s));
        Map<Long, Exercise> exerciseMap = exercises.stream().collect(Collectors.toMap(Exercise::getSid, e -> e));
        ClassEntity classEntity = classDao.find(classId);
        List<ExerciseDetail> dtos = new LinkedList<>();
        Map<String, Object> param = new HashMap<>();
        param.put(ScoreTableDao.PARAM_VID, schemeId);
        param.put(ScoreTableDao.PARAM_CID, classId);
        for (Long sid : studentMap.keySet()) {
            Student student = studentMap.get(sid);
            Exercise exercise = exerciseMap.get(sid);
            if (exercise == null) {
                log.info("学期{}教师{}作业表{}班级{}题目{}学生{}没有做题数据", term, teacherId, schemeId, classId, problemId, student.getId());
                continue;
            }
            param.put(ScoreTableDao.PARAM_SID, sid);
            List<ScoreTable> scoreList = scoreTableDao.findByParams(param);
            if (scoreList.size() <= 0) {
                continue;
            }
            ScoreTable scoreTable = scoreList.get(0);

            ExerciseDetail dto = new ExerciseDetail();
            BeanUtils.copyProperties(exercise, dto);
            dto.setClassName(classEntity.getName());
            dto.setUsername(student.getUsername());
            dto.setStudentId(student.getId());
            dto.setName(student.getName());
            dto.setSex(student.getSex());
            dto.setEContent(XmlUtil.getContent(exercise.getContent(), XML_TAG_EXERCISE_CONTENT));
            dto.setComment(XmlUtil.getContent(exercise.getComment(), XML_TAG_EXERCISE_COMMENT));
            dto.setErrorOrder(parseErrorOrder(exercise.getErrorOrder()));
            // 在这道题的编程分
            float score = (exercise.getQualityScore() * (100 - scoreTable.getProcessProportion()) + exercise.getProcessScore() * scoreTable.getProcessProportion()) / 100;
            dto.setProgramScore(score);
            // 2:在score table已被评分，不可再评分
            dto.setQualityReadOnly(parseIfNull(exercise.getManualQualityScore(), 0) == 2 ? 0 : 1);
            dto.setProcessReadOnly(parseIfNull(exercise.getManualProcessScore(), 0) == 2 ? 0 : 1);
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(ExerciseDetail.class, sortPropertyName, sortRule, "className"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public void autoScoreAsyncUpdate(List<Exercise> exercises, Long schemeId, Long classId) {
        Map<Long, List<Exercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
        HashMap<String, Long> param = new HashMap<>();
        param.put(ScoreTableDao.PARAM_VID, schemeId);
        param.put(ScoreTableDao.PARAM_CID, classId);
        List<ScoreTable> scoreTables = scoreTableDao.findByParams(param);
        if (scoreTables == null || scoreTables.size() <= 0) {
            log.info("作业表{}班级{}没有分数表", schemeId, classId);
            throw new DataSimpleException("该班级、作业表没有分数表");
        }
        List<Exercise> needUpdate = new LinkedList<>();
        for (List<Exercise> list : proExeMap.values()) {
            needUpdate.addAll(AutoScore.fill(list).setProcessProportion(scoreTables.get(0).getProcessProportion()).auto().getNeedUpdateList());
        }
        SCHEDULED_THREAD_POOL.submit(() -> {
            for (Exercise exercise : needUpdate) {
                exerciseDao.updateAllScore(exercise.getEid(), exercise.getProcessScore(), exercise.getQualityScore(), exercise.getScore());
            }
        });
    }

    @Override
    public void autoScoreUpdate(List<Exercise> exercises, Long schemeId, Long classId) {
        Map<Long, List<Exercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
        List<ExerciseComplexity> exerciseComplexityList = exerciseComplexityDao.selectEscByCidAndVid(classId, schemeId);
        Map<Long, List<ExerciseComplexity>>  escRange = exerciseComplexityList.stream().collect(Collectors.groupingBy(ExerciseComplexity::getPid));
//        Map<Long, List<ExerciseScoringCriteria>>  escRange = exerciseComplexityDao.
//                selectEscByPidsAndCid(Arrays.asList(proExeMap.keySet().toArray(new Long[0])), classId, schemeId).
//                stream().collect(Collectors.groupingBy(ExerciseScoringCriteria::getPid));
        HashMap<String, Long> param = new HashMap<>();
        param.put(ScoreTableDao.PARAM_VID, schemeId);
        param.put(ScoreTableDao.PARAM_CID, classId);
        List<ScoreTable> scoreTables = scoreTableDao.findByParams(param);
        if (scoreTables == null || scoreTables.size() <= 0) {
            log.info("作业表{}班级{}没有分数表", schemeId, classId);
            throw new DataSimpleException("该班级、作业表没有分数表");
        }
        Integer proportion = scoreTables.get(0).getProcessProportion();
//        List<ExerciseScoringCriteria> needUpdate = new LinkedList<>();
        List<ExerciseScoringCriteria> needUpdate = Collections.synchronizedList(new LinkedList<>());
        proExeMap.values().parallelStream().forEach(proExeList->{
            List<ExerciseScoringCriteria>  list = ExerciseScoringCriteria.buildExerciseScoringCriteria(proExeList,escRange.get(proExeList.get(0).getPid()));
            needUpdate.addAll(ExerciseGrader2.setup(list).setProcessProportion(proportion).score(proExeMap.get(list.get(0).getPid())));
        });
//        for (List<ExerciseScoringCriteria> list : escRange.values()) {
//            needUpdate.addAll(ExerciseGrader2.setup(list).setProcessProportion(proportion).score(proExeMap.get(list.get(0).getPid())));
//        }
        for (ExerciseScoringCriteria exercise : needUpdate) {
            exerciseDao.updateAllScore(exercise.getEid(), exercise.getProcessScore(), exercise.getQualityScore(), exercise.getScore());
        }
    }

    @Override
    public boolean setToAuto(Long schemeId, Long classId) {
        exerciseDao.setToAuto(schemeId, classId);
        return true;
    }

    private String parseErrorOrder(String errorOrder) {
        // 解析错误测试数据集合
        if (errorOrder != null) {
            errorOrder = errorOrder.replaceAll("<br>", "\n");
            errorOrder = errorOrder.substring(1, errorOrder.length() - 1);
        }
        return errorOrder;
    }

    @Override
    public AnyviewPageInfo<SchemeClassDto> classDataListOfHomework(Long teacherId, Long courseId, Long schemeId, String term, Integer proportion, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        // 班级
        List<ClassEntity> classes = classDao.findListByHomeworkArrange(term, teacherId, courseId, schemeId);
        if (classes == null || classes.size() <= 0) {
            throw new DataSimpleException("作业表未关联班级");
        }
        classes = classes.stream().filter(c -> search == null || "".equals(search) || c.getName().contains(search)).collect(Collectors.toList());
        // 人数
        classes.forEach(c -> c.setStudentCount((long) classAndStudentDao.howManyStudents(c.getId())));
        // 问题
        List<Question> questions = questionDao.findBySchemeId(schemeId);
        if (questions == null || questions.size() <= 0) {
            throw new DataSimpleException("没有题目");
        }
        Map<Integer, List<Question>> chapterQuesMap = questions.stream().collect(Collectors.groupingBy(Question::getChapter));
        List<Integer> chapterList = chapterQuesMap.keySet().stream().sorted().collect(Collectors.toList());
        // 各个班
        List<SchemeClassDto> dtos = new LinkedList<>();
        for (ClassEntity cla : classes) {
            // 数据
            List<Exercise> exercises = exerciseDao.findSimpleListBySCVP(null,cla.getId(),schemeId,null);
            if (exercises == null || exercises.size() <= 0) {
                continue;
            }
            Map<Long, List<Exercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
            // 通过题目的目标人数
            int target = (int) Math.ceil (1.0 * proportion * cla.getStudentCount() / 100);
            int passNum = 0;
            int quesNum = 0;
            List<String> chapters = new LinkedList<>();
            // 各章节
            for (Integer chapter : chapterList) {
                int chapterPassCount = 0;
                // 各题目
                List<Question> quesList = chapterQuesMap.get(chapter);
                quesNum += quesList.size();
                for (Question question : quesList) {
                    List<Exercise> list = proExeMap.get(question.getId());
                    if (list == null || list.size() <= 0) {
                        continue;
                    }
                    // 大于目标则加1
                    chapterPassCount += (int) list.stream().filter(e -> e.getExerciseStatus() == 2).count() >= target ? 1 : 0;
                }
                chapters.add(String.valueOf(chapter) + '-' + chapterPassCount + '/' + quesList.size());
                passNum += chapterPassCount;
            }
            SchemeClassDto dto = new SchemeClassDto();
            dto.setCid(cla.getId());
            dto.setVid(schemeId);
            dto.setClassName(cla.getName());
            dto.setStudentAmount(Math.toIntExact(cla.getStudentCount()));
            dto.setPassNumInt(passNum);
            // DONE: 这个不是题目总数吗，为什么设置章节数
            dto.setAllNumInt(quesNum);
            dto.setPassNum(String.valueOf(passNum) + '/' + questions.size());
            dto.setChapters(chapters);
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(SchemeClassDto.class, sortPropertyName, sortRule, "className"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public Map<String, Object> classDataAvg(Long teacherId, String term, Long courseId, Long schemeId, List<Long> classIdList) {
        Map<String, Object> resMap = new HashMap<>();
        float qualityScoreAvg = 0f, processScoreAvg = 0f, score = 0f;
        long accumTimeAvg = 0;
        int passNumAvg = 0;
        // 每个班
        List<Exercise> exercises = new LinkedList<>();
        for (Long classId : classIdList) {
            List<Exercise> classExercises = exerciseDao.findSimpleListBySCVP(null,classId,schemeId,null);
            if (classExercises == null || classExercises.size() <= 0) {
                continue;
            }
            autoScoreUpdate(classExercises, schemeId, classId);
            exercises.addAll(classExercises);
        }
        for (Exercise exercise : exercises) {
            qualityScoreAvg += exercise.getQualityScore();
            processScoreAvg += exercise.getProcessScore();
            score += exercise.getScore();
            accumTimeAvg += exercise.getAccumTime();
            passNumAvg += exercise.getExerciseStatus() == 2 ? 1 : 0;
        }
        int stuCount = (int) exercises.stream().map(Exercise::getSid).distinct().count();
        // 平均每个做题数据的分数
        resMap.put("processScoreAvg", processScoreAvg / exercises.size());
        resMap.put("qualityScoreAvg", qualityScoreAvg / exercises.size());
        resMap.put("scoreAvg", score / exercises.size());
        // 平均每人时长、通过题数
        resMap.put("accumTimeAvg", accumTimeAvg / stuCount);
        resMap.put("passNumAvg", passNumAvg / stuCount);
        return resMap;
    }

    @Override
    public AnyviewPageInfo<StuScore> studentDataListOfHomework(Long teacherId, String term, Long courseId, Long schemeId, List<Long> classIds, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        List<StuScore> dtos = Collections.synchronizedList(new LinkedList<>());
        Scheme scheme = schemeDao.find(schemeId);
        if (scheme.getQuestionType().equals(SchemeEnum.questionKind.CODE_QUESTION.getValue())) {
            List<Question> questions = questionDao.findBySchemeId(schemeId);
            // 题目
            if (questions == null || questions.size() <= 0) {
                log.info("作业表{}没有题目", schemeId);
                throw new DataSimpleException("该作业表没有题目");
            }
            // 分章节
            Map<Integer, List<Question>> chapterQuesMap = questions.stream().collect(Collectors.groupingBy(Question::getChapter));
            List<Integer> chapterList = chapterQuesMap.keySet().stream().sorted().collect(Collectors.toList());
            // 各班
            for (Long classId : classIds) {
                ClassEntity classEntity = classDao.find(classId);
                List<Student> students = studentDao.findByClassId(classId);
                students = students.stream()
                        // 筛选
                        .filter(s -> search == null || "".equals(search) || classEntity.getName().contains(search) || s.getUsername().contains(search) || s.getName().contains(search))
                        .collect(Collectors.toList());
                // 学生全被过滤，不继续
                if (students.size() <= 0) {
                    continue;
                }
                List<Exercise> exercises = exerciseDao.findSimpleListBySCVP(null, classId, schemeId, null);
                if (exercises == null || exercises.size() <= 0) {
                    log.info("班级{}作业表{}没有做题数据", classId, schemeId);
                    exercises = Collections.emptyList();
                }

                //TODO 取消懒加载，由user和scheme接管  暂不优化，先兼容本学期
                //初始化scoreTable
                HashMap<String, Long> param = new HashMap<>();
                param.put(ScoreTableDao.PARAM_VID, schemeId);
                param.put(ScoreTableDao.PARAM_CID, classId);
                List<Long> existedSids = scoreTableDao.findByParams(param).stream().map(ScoreTable::getSid).collect(Collectors.toList());
                Integer practiceProportion = scoreTableDao.findPracticeProportion(schemeId, classId);
                Integer processProportion = scoreTableDao.findProcessProportion(schemeId, classId);
                //过滤已添加的成绩表
                List<ScoreTable> needInsert = students.stream().filter(student -> !existedSids.contains(student.getId())).map(student -> {
                    //埋点
                    log.error("studentDataListOfScheme方法懒加载触发,sid:{},cid:{},vid:{}", student.getId(), classId, schemeId);
                    ScoreTable scoreTable = new ScoreTable();
                    scoreTable.setPassNum(0);
                    scoreTable.setCorrectFlag(0);
                    scoreTable.setTotalTime(0L);
                    scoreTable.setSid(student.getId());
                    scoreTable.setCid(classId);
                    scoreTable.setVid(schemeId);
                    scoreTable.setProcessProportion(practiceProportion);
                    scoreTable.setProcessProportion(processProportion);
                    return scoreTable;
                }).collect(Collectors.toList());

                if (needInsert.size() > 0) {
                    scoreTableDao.insertAll(needInsert);
                }

                // 自动评分
                autoScoreUpdate(exercises, schemeId, classId);
                Map<Long, List<Exercise>> stuExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getSid));
                // 每个学生
                students.parallelStream().forEach(student -> {
                    List<Exercise> list = stuExeMap.get(student.getId());
                    if (list == null || list.size() <= 0) {
                        log.info("班级{}作业表{}学生{}没有做题数据", classId, schemeId, student.getId());
                        return;
                    }
                    Map<Long, Exercise> proExeMap = list.stream().collect(Collectors.toMap(Exercise::getPid, e -> e));
                    List<String> chapters = new LinkedList<>();
                    int passNum = 0;
                    float qualityScore = 0f, processScore = 0f, score = 0f;
                    long accumTime = 0;
                    // 学生的章节
                    for (Integer chapter : chapterList) {
                        List<Question> quesList = chapterQuesMap.get(chapter);
                        int chapterPass = 0;
                        for (Question question : quesList) {
                            Exercise exercise = proExeMap.get(question.getId());
                            if (exercise == null) {
                                log.info("班级{}作业表{}学生{}题目{}没有做题数据", classId, schemeId, student.getId(), question.getId());
                                continue;
                            }
                            chapterPass += exercise.getExerciseStatus() == 2 ? 1 : 0;

                            qualityScore += exercise.getQualityScore();
                            processScore += exercise.getProcessScore();
                            score += exercise.getScore();
                            accumTime += exercise.getAccumTime();
                        }
                        chapters.add(String.valueOf(chapter) + '-' + chapterPass + '/' + quesList.size());
                        passNum += chapterPass;
                    }
                    StuScore dto = new StuScore();
                    dto.setSid(student.getId());
                    dto.setVid(schemeId);
                    dto.setCid(classId);
                    dto.setCourseId(courseId);
                    dto.setClassName(classEntity.getName());
                    dto.setUsername(student.getUsername());
                    dto.setName(student.getName());
                    dto.setSex(student.getSex());
                    dto.setQualityScore(qualityScore / proExeMap.size());
                    dto.setProcessScore(processScore / proExeMap.size());
                    dto.setScore(score / proExeMap.size());
                    dto.setPassNum(String.valueOf(passNum) + '/' + proExeMap.size());
                    dto.setPassNumInt(passNum);
                    dto.setAllNumInt(proExeMap.size());
                    dto.setTotalTime(accumTime);
                    dto.setChapters(chapters);
                    dto.setQualityReadOnly(0);
                    dto.setProcessReadOnly(0);
                    dtos.add(dto);
                });
            }
            dtos.sort(new SortComparator(StuScore.class, sortPropertyName, sortRule, "className"));
            return PageUtil.toPage(dtos, pageNumber, pageSize);
        } else if (scheme.getQuestionType().equals(SchemeEnum.questionKind.LAB_QUESTION.getValue())) {
            List<LabQuestion> questions = labQuestionDao.findBySchemeId(schemeId);
            // 题目
            if (questions == null || questions.size() <= 0) {
                log.info("作业表{}没有题目", schemeId);
                throw new DataSimpleException("该作业表没有题目");
            }
            // 将题目按章节进行划分
            Map<Integer, List<LabQuestion>> chapterLabQuesMap = questions.stream().collect(Collectors.groupingBy(LabQuestion::getChapter));
            // 获取章节 keySet获取所有键
            List<Integer> chapterList = chapterLabQuesMap.keySet().stream().sorted().collect(Collectors.toList());
            // 遍历各班级
            for (Long classId : classIds) {
                ClassEntity classEntity = classDao.find(classId);
                List<Student> students = studentDao.findByClassId(classId);
                students = students.stream()
                        .filter(s -> search == null || "".equals(search) || classEntity.getName().contains(search) || s.getUsername().contains(search) || s.getName().contains(search))
                        .collect(Collectors.toList());
                if (students.size() <= 0) {
                    continue;
                }
                List<Exercise> exercises = exerciseDao.findSimpleListBySCVP(null, classId, schemeId, null);
                if (exercises == null || exercises.size() <= 0) {
                    log.info("班级{}作业表{}没有做题数据", classId, schemeId);
                    throw new DataSimpleException("该作业表没有做题数据");
                    // todo 实验题类型的作业表的数据获取和设置
                    //exercises = Collections.emptyList();
                }
                HashMap<String, Long> param = new HashMap<>();
                param.put(ScoreTableDao.PARAM_VID, schemeId);
                param.put(ScoreTableDao.PARAM_CID, classId);
                List<Long> existedSids = scoreTableDao.findByParams(param).stream().map(ScoreTable::getSid).collect(Collectors.toList());
                Integer practiceProportion = scoreTableDao.findPracticeProportion(schemeId, classId);
                Integer processProportion = scoreTableDao.findProcessProportion(schemeId, classId);
                //过滤已添加的成绩表
                List<ScoreTable> needInsert = students.stream().filter(student -> !existedSids.contains(student.getId())).map(student -> {
                    //埋点
                    log.error("studentDataListOfScheme方法懒加载触发,sid:{},cid:{},vid:{}", student.getId(), classId, schemeId);
                    ScoreTable scoreTable = new ScoreTable();
                    scoreTable.setPassNum(0);
                    scoreTable.setCorrectFlag(0);
                    scoreTable.setTotalTime(0L);
                    scoreTable.setSid(student.getId());
                    scoreTable.setCid(classId);
                    scoreTable.setVid(schemeId);
                    scoreTable.setProcessProportion(practiceProportion);
                    scoreTable.setProcessProportion(processProportion);
                    return scoreTable;
                }).collect(Collectors.toList());

                if (needInsert.size() > 0) {
                    scoreTableDao.insertAll(needInsert);
                }

                // 自动评分
                autoScoreUpdate(exercises, schemeId, classId);
                Map<Long, List<Exercise>> stuExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getSid));
                // 每个学生
                students.parallelStream().forEach(student -> {
                    List<Exercise> list = stuExeMap.get(student.getId());
                    if (list == null || list.size() <= 0) {
                        log.info("班级{}作业表{}学生{}没有做题数据", classId, schemeId, student.getId());
                        return;
                    }
                    Map<Long, Exercise> proExeMap = list.stream().collect(Collectors.toMap(Exercise::getPid, e -> e));
                    List<String> chapters = new LinkedList<>();
                    int passNum = 0;
                    float qualityScore = 0f, processScore = 0f, score = 0f;
                    long accumTime = 0;
                    // 学生的章节
                    for (Integer chapter : chapterList) {
                        List<LabQuestion> quesList = chapterLabQuesMap.get(chapter);
                        int chapterPass = 0;
                        for (LabQuestion labQuestion : quesList) {
                            Exercise exercise = proExeMap.get(labQuestion.getId());
                            if (exercise == null) {
                                log.info("班级{}作业表{}学生{}题目{}没有做题数据", classId, schemeId, student.getId(), labQuestion.getId());
                                continue;
                            }
                            chapterPass += exercise.getExerciseStatus() == 2 ? 1 : 0;

                            qualityScore += exercise.getQualityScore();
                            processScore += exercise.getProcessScore();
                            score += exercise.getScore();
                            accumTime += exercise.getAccumTime();
                        }
                        chapters.add(String.valueOf(chapter) + '-' + chapterPass + '/' + quesList.size());
                        passNum += chapterPass;
                    }
                    StuScore dto = new StuScore();
                    dto.setSid(student.getId());
                    dto.setVid(schemeId);
                    dto.setCid(classId);
                    dto.setCourseId(courseId);
                    dto.setClassName(classEntity.getName());
                    dto.setUsername(student.getUsername());
                    dto.setName(student.getName());
                    dto.setSex(student.getSex());
                    dto.setQualityScore(qualityScore / proExeMap.size());
                    dto.setProcessScore(processScore / proExeMap.size());
                    dto.setScore(score / proExeMap.size());
                    dto.setPassNum(String.valueOf(passNum) + '/' + proExeMap.size());
                    dto.setPassNumInt(passNum);
                    dto.setAllNumInt(proExeMap.size());
                    dto.setTotalTime(accumTime);
                    dto.setChapters(chapters);
                    dto.setQualityReadOnly(0);
                    dto.setProcessReadOnly(0);
                    dtos.add(dto);
                });
            }
            dtos.sort(new SortComparator(StuScore.class, sortPropertyName, sortRule, "className"));
            return PageUtil.toPage(dtos, pageNumber, pageSize);
        }
        throw new RuntimeException("题目类型错误，既非编程题也非实验题");
    }

//            for (Student student : students) {
//                List<Exercise> list = stuExeMap.get(student.getId());
//                if (list == null || list.size() <= 0) {
//                    log.info("班级{}作业表{}学生{}没有做题数据", classId, schemeId, student.getId());
//                    continue;
//                }
//                Map<Long, Exercise> proExeMap = list.stream().collect(Collectors.toMap(Exercise::getPid, e -> e));
//                List<String> chapters = new LinkedList<>();
//                int passNum = 0;
//                float qualityScore = 0f, processScore = 0f, score = 0f;
//                long accumTime = 0;
//                // 学生的章节
//                for (Integer chapter : chapterList) {
//                    List<Question> quesList = chapterQuesMap.get(chapter);
//                    int chapterPass = 0;
//                    for (Question question : quesList) {
//                        Exercise exercise = proExeMap.get(question.getId());
//                        if (exercise == null) {
//                            log.info("班级{}作业表{}学生{}题目{}没有做题数据", classId, schemeId, student.getId(), question.getId());
//                            continue;
//                        }
//                        chapterPass += exercise.getExerciseStatus() == 2 ? 1 : 0;
//
//                        qualityScore += exercise.getQualityScore();
//                        processScore += exercise.getProcessScore();
//                        score += exercise.getScore();
//                        accumTime += exercise.getAccumTime();
//                    }
//                    chapters.add(String.valueOf(chapter) + '-' + chapterPass + '/' + quesList.size());
//                    passNum += chapterPass;
//                }
//                StuScore dto = new StuScore();
//                dto.setSid(student.getId());
//                dto.setVid(schemeId);
//                dto.setCid(classId);
//                dto.setCourseId(courseId);
//                dto.setClassName(classEntity.getName());
//                dto.setUsername(student.getUsername());
//                dto.setName(student.getName());
//                dto.setSex(student.getSex());
//                dto.setQualityScore(qualityScore / proExeMap.size());
//                dto.setProcessScore(processScore / proExeMap.size());
//                dto.setScore(score / proExeMap.size());
//                dto.setPassNum(String.valueOf(passNum) + '/' + proExeMap.size());
//                dto.setPassNumInt(passNum);
//                dto.setAllNumInt(proExeMap.size());
//                dto.setTotalTime(accumTime);
//                dto.setChapters(chapters);
//                dto.setQualityReadOnly(0);
//                dto.setProcessReadOnly(0);
//                dtos.add(dto);
//            }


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
            dto.setEContent(Objects.isNull(dto.getEContent())? null : XmlUtil.getText(dto.getEContent()));
            dto.setEComment(Objects.isNull(dto.getEComment())? null : XmlUtil.getText(dto.getEComment()));
            // 分数设置为不可修改
            dto.setQualityReadOnly(0);
            dto.setProcessReadOnly(0);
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
        dto.setCompRightAvg(passSize == 0? 0 : crPass * 1f / passSize);
        dto.setCompErrorAvg(passSize == 0? 0 : cePass * 1f / passSize);
        dto.setRunRightAvg(passSize == 0? 0 : rrPass * 1f / passSize);
        dto.setRunErrorAvg(passSize == 0? 0 : rePass * 1f / passSize);
        dto.setAccumTimeAvg(passSize == 0? 0 : atPass / passSize);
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
        questions = questions.stream().filter(q -> search == null || "".equals(search) || search.equals("第" + q.getChapter() + "章") || StringUtils.containsIgnoreCase(q.getName(), search) || StringUtils.containsIgnoreCase(q.getRemark(), search)).collect(Collectors.toList());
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
                continue;
            }
            StuExerciseDetail dto = new StuExerciseDetail();
            BeanUtils.copyProperties(exercise, dto);
            dto.setEContent(exercise.getContent() == null ? null : XmlUtil.getContent(exercise.getContent(), XML_TAG_EXERCISE_CONTENT));
            dto.setEComment(exercise.getComment() == null ? null : XmlUtil.getContent(exercise.getComment(), XML_TAG_EXERCISE_COMMENT));
            dto.setErrorOrder(parseErrorOrder(exercise.getErrorOrder()));
            BeanUtils.copyProperties(question, dto);
            dto.setQuestionId(question.getId());
            dto.setChapter("第" + question.getChapter() + "章");
            dto.setQuestionName(question.getName());
            dto.setMemo(question.getRemark());
            dto.setStdAnswer(null);

            dto.setScore(exercise.getScore());

            if (Objects.nonNull(teacherId)) {
                // 2：score table被手动评分后，每道题的分数不可修改
                dto.setQualityReadOnly(parseIfNull(exercise.getManualQualityScore(), 0) == 2 ? 0 : 1);
                dto.setProcessReadOnly(parseIfNull(exercise.getManualProcessScore(), 0) == 2 ? 0 : 1);
            } else {
                // 不是教师
                // 去掉分数
                dto.setQualityScore(null);
                dto.setProcessScore(null);
                dto.setScore(null);
                // 每道题的分数不可修改
                dto.setQualityReadOnly(0);
                dto.setProcessReadOnly(0);
            }

            dtos.add(dto);
        }
        dtos.sort(new SortComparator(StuExerciseDetail.class, sortPropertyName, sortRule, "questionName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public long updateScore(Long eid, Float score, Integer type) {
        Exercise exercise = exerciseDao.find(eid);
        Map<String, Object> param = new HashMap<>();
        param.put(ScoreTableDao.PARAM_SID, exercise.getSid());
        param.put(ScoreTableDao.PARAM_VID, exercise.getVid());
        param.put(ScoreTableDao.PARAM_CID, exercise.getCid());
        List<ScoreTable> scoreTables = scoreTableDao.findByParams(param);
        if (scoreTables.size() < 1) {
            throw new RuntimeException("分数比缺失");
        }
        int count = schemeContentTableDao.getCountBySchemeId(exercise.getVid());
        ScoreTable scoreTable = scoreTables.get(0);
        Float programScore = scoreTable.getProgramScore();
        Integer ps = scoreTable.getPracticeProportion();
        Integer pe = scoreTable.getProcessProportion();
        // 质量分
        if (type == 1 && parseIfNull(exercise.getManualQualityScore(), 0) != 2) {
            float newExeScore = (exercise.getProcessScore() * pe + score * (100 - pe)) / 100;
            // 相关分数
            float newProgram = (programScore * count - exercise.getScore() + newExeScore) / count;
            float newScore = (newProgram * (100 - ps) + scoreTable.getPracticeScore() * ps) / 100;
            scoreTable.setProgramScore(newProgram);
            scoreTable.setScore(newScore);
            scoreTableDao.update(scoreTable);

            exercise.setQualityScore(score);
            exercise.setScore(newExeScore);
            exercise.setManualQualityScore(1);
            return update(exercise);
        } else if (type == 2 && parseIfNull(exercise.getManualProcessScore(), 0) != 2) {
            float newExeScore = (score * pe + exercise.getQualityScore() * (100 - pe)) / 100;
            // 相关分数
            float newProgram = (programScore * count - exercise.getScore() + newExeScore) / count;
            float newScore = (newProgram * (100 - ps) + scoreTable.getPracticeScore() * ps) / 100;
            scoreTable.setProgramScore(newProgram);
            scoreTable.setScore(newScore);
            scoreTableDao.update(scoreTable);
            // 过程分
            exercise.setProcessScore(score);
            exercise.setScore(newExeScore);
            exercise.setManualProcessScore(1);
            return update(exercise);
        }
        throw new DataSimpleException("不可修改");
    }

    @Override
    public List<VisualDto<Integer, Integer>> visualScheme(Long schemeId, List<Long> classIds, int proportion) {
        List<VisualDto<Integer, Integer>> dtos = new LinkedList<>();
        // 题目
        List<Question> questions = questionDao.findBySchemeId(schemeId);
        if (questions == null || questions.size() <= 0) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        // 按章节分类
        Map<Integer, List<Question>> chaQueMap = questions.stream().collect(Collectors.groupingBy(Question::getChapter));
        // 做题数据
        List<Exercise> exercises = new LinkedList<>();
        // 总人数
        int num = 0;
        for (Long classId : classIds) {
            List<Exercise> exerciseList = exerciseDao.simpleFindList(null, null, null, schemeId, null, classId, null);
            if (exerciseList == null || exerciseList.size() <= 0) {
                log.info("作业表{}班级{}没有做题数据", schemeId, classId);
                continue;
            }
            exercises.addAll(exerciseList);
            num += classAndStudentDao.howManyStudents(classId);
        }
        // 目标人数
        int target = num * proportion / 100;
        // 做题数据按题目分类
        Map<Long, List<Exercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
        // 遍历章节
        for (Integer chapter : chaQueMap.keySet()) {
            List<Question> questionList = chaQueMap.get(chapter);
            int chaPast = 0;
            for (Question question : questionList) {
                List<Exercise> exerciseList = proExeMap.get(question.getId());
                if (exerciseList == null || exerciseList.size() <= 0) {
                    log.info("作业表{}题目{}没有做题数据", schemeId, question.getId());
                    continue;
                }
                long count = exerciseList.stream().filter(e -> e.getExerciseStatus() == 2).count();
                // 大于目标人数就+1
                chaPast += count >= target ? 1 : 0;
            }
            dtos.add(new VisualDto<>(chapter, "第" + chapter + "章", chaPast, questionList.size()));
        }
        // 默认按章节排序
        dtos.sort(new SortComparator(VisualDto.class, "id"));
        return dtos;
    }

    @Override
    public List<VisualDto<Long, Integer>> visualSchemeChapter(Long schemeId, List<Long> classIds, Integer chapter) {
        List<Question> questionList = questionDao.findBySchemeId(schemeId);
        if (questionList == null || questionList.size() <= 0) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("作业表没有题目");
        }
        // 筛选出指定章节
        List<Question> questions = questionList.stream().filter(q -> Objects.equals(q.getChapter(), chapter)).collect(Collectors.toList());
        List<Exercise> allExercise = new LinkedList<>();
        for (Long classId : classIds) {
            List<Exercise> exerciseList = exerciseDao.simpleFindList(null, null, null, schemeId, null, classId, null);
            if (exerciseList == null || exerciseList.size() <= 0) {
                log.info("作业表{}班级{}没有做题数据", schemeId, classId);
                continue;
            }
            allExercise.addAll(exerciseList);
        }
        Map<Long, List<Exercise>> proExeMap = allExercise.stream().collect(Collectors.groupingBy(Exercise::getPid));
        // 遍历题目
        List<VisualDto<Long, Integer>> dtos = new LinkedList<>();
        for (Question question : questions) {
            List<Exercise> exercises = proExeMap.get(question.getId());
            if (exercises == null || exercises.size() <= 0) {
                log.info("作业表{}题目{}没有做题数据", schemeId, question.getId());
                continue;
            }
            long count = exercises.stream().filter(e -> e.getExerciseStatus() == 2).count();
            dtos.add(new VisualDto<>(question.getId(), question.getName(), (int) count));
        }
        dtos.sort(new SortComparator(VisualDto.class, "name"));
        return dtos;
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
                    continue;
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
                    continue;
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

        accumNumList.sort(Comparator.comparing(VisualDto::getName));
        cmpRightList.sort(Comparator.comparing(VisualDto::getName));
        cmpErrorList.sort(Comparator.comparing(VisualDto::getName));
        runRightList.sort(Comparator.comparing(VisualDto::getName));
        runErrorList.sort(Comparator.comparing(VisualDto::getName));
        accumTimeList.sort(Comparator.comparing(VisualDto::getName));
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
                continue;
            }

            // 全班
            List<Exercise> exercises = allProExeMap.get(id);
            if (exercises == null || exercises.size() <= 0) {
                log.info("作业表{}班级{}题目{}没有做题数据", schemeId, studentId, id);
                continue;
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
        cmpRightList.sort(Comparator.comparing(VisualDto::getName));
        cmpErrorList.sort(Comparator.comparing(VisualDto::getName));
        runRightList.sort(Comparator.comparing(VisualDto::getName));
        runErrorList.sort(Comparator.comparing(VisualDto::getName));
        accumTimeList.sort(Comparator.comparing(VisualDto::getName));
        Map<String, Object> res = new HashMap<>(5);
        res.put("cmpRightList", cmpRightList);
        res.put("cmpErrorList", cmpErrorList);
        res.put("runRightList", runRightList);
        res.put("runErrorList", runErrorList);
        res.put("accumTimeList", accumTimeList);
        return res;
    }

    @Override
    public StuRecentHotDetailDto stuRecentDetail(Long teacherId,List<Long> classIds, Long courseId, Long schemeId, Long startTime, Long endTime) {

        if (CollectionUtils.isEmpty(classIds)){
            classIds = classDao.findListByHomeworkArrange(AnyviewSystemUtil.getThisTerm(),teacherId,courseId,schemeId).
                    stream().map(ClassEntity::getId).collect(Collectors.toList());
        }
        if (CollectionUtils.isEmpty(classIds)){
            throw new DataSimpleException("该教师课程作业表未绑定班级");
        }
        //从redis获取数据
        Set<Object> compileOperation = getStuOperation(classIds,schemeId,startTime,endTime,RedisConstants.COMPILE_STRING);
        Set<Object> runOperation = getStuOperation(classIds,schemeId,startTime,endTime,RedisConstants.RUN_STRING);
        Set<Object> debugOperation = getStuOperation(classIds,schemeId,startTime,endTime,RedisConstants.DEBUG_STRING);
        //聚合成Map<StudentId,count>
        Map<Long, Long> compileOperationMap = compileOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                collect(Collectors.groupingBy(StuOperationInfo::getSid,Collectors.counting()));

        Map<Long, Long> runOperationMap = runOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                collect(Collectors.groupingBy(StuOperationInfo::getSid,Collectors.counting()));

        Map<Long, Long> debugOperationMap = debugOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                collect(Collectors.groupingBy(StuOperationInfo::getSid,Collectors.counting()));
        Map<Long, Long> completeOperationMap = runOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                filter(o -> o.getErrorDataCount()==0).
                distinct().
                collect(Collectors.groupingBy(StuOperationInfo::getSid,Collectors.counting()));
        Map<Long, Integer> errorDataMap = runOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                filter(o -> o.getErrorDataCount()!=0).
                collect(Collectors.groupingBy(StuOperationInfo::getSid,Collectors.summingInt(StuOperationInfo::getErrorDataCount)));
        List<Student> studentList = new LinkedList<>();
        classDao.findListByIds(classIds).forEach(classEntity -> {
            List<Student> sList = studentDao.findByClassId(classEntity.getId());
            sList.forEach(s->s.setClassName(classEntity.getName()));
            sList.forEach(s->s.setClassId(classEntity.getId()));
            studentList.addAll(sList);
        });
        Map<Long, Student> studentMap = studentList.stream().collect(Collectors.toMap(Student::getId, s -> s, (existing, replacement) -> existing));
        List<StuRecentHotDetailDto.StudentHotInfo> mostCompleteStu = new LinkedList<>();
        List<StuRecentHotDetailDto.StudentHotInfo> mostCompileStu = new LinkedList<>();
        List<StuRecentHotDetailDto.StudentHotInfo> mostRunStu = new LinkedList<>();
        List<StuRecentHotDetailDto.StudentHotInfo> mostDebugStu = new LinkedList<>();
        List<StuRecentHotDetailDto.StudentHotInfo> mostErrorDataStu = new LinkedList<>();
        studentMap.forEach((sid,student)->{
            mostCompleteStu.add(new StuRecentHotDetailDto.StudentHotInfo(student.getId(),student.getUsername(),student.getName(),student.getClassId(),student.getClassName(),completeOperationMap.getOrDefault(sid,0L).intValue()));

            if (!Objects.isNull(runOperationMap.get(sid))){
                mostRunStu.add(new StuRecentHotDetailDto.StudentHotInfo(student.getId(),student.getUsername(),student.getName(),student.getClassId(),student.getClassName(),runOperationMap.get(sid).intValue()));
            }

            if (!Objects.isNull(debugOperationMap.get(sid))){
                mostDebugStu.add(new StuRecentHotDetailDto.StudentHotInfo(student.getId(),student.getUsername(),student.getName(),student.getClassId(),student.getClassName(),debugOperationMap.get(sid).intValue()));
            }

            if (!Objects.isNull(compileOperationMap.get(sid))){
                int count = compileOperationMap.get(sid).intValue() - runOperationMap.getOrDefault(sid,0L).intValue()
                        - debugOperationMap.getOrDefault(sid,0L).intValue();
                if (count!=0) {
                    mostCompileStu.add(new StuRecentHotDetailDto.StudentHotInfo(student.getId(),student.getUsername(),student.getName(),student.getClassId(),student.getClassName(),count));
                }
            }

            if (!Objects.isNull(errorDataMap.get(sid))){
                mostErrorDataStu.add(new StuRecentHotDetailDto.StudentHotInfo(student.getId(),student.getUsername(),student.getName(),student.getClassId(),student.getClassName(), errorDataMap.get(sid)));
            }
        });
        StuRecentHotDetailDto stuRecentHotDetailDto = new StuRecentHotDetailDto();

        stuRecentHotDetailDto.setMostErrorDataStu(StuRecentHotDetailDto.getMostList(mostErrorDataStu));
        stuRecentHotDetailDto.setMostDebugStu(StuRecentHotDetailDto.getMostList(mostDebugStu));
        stuRecentHotDetailDto.setMostRunStu(StuRecentHotDetailDto.getMostList(mostRunStu));
        stuRecentHotDetailDto.setMostCompileStu(StuRecentHotDetailDto.getMostList(mostCompileStu));
        stuRecentHotDetailDto.setMostCompleteStu(StuRecentHotDetailDto.getMostList(mostCompleteStu));
        stuRecentHotDetailDto.setLeastCompleteStu(StuRecentHotDetailDto.getLeastList(mostCompleteStu));

        return stuRecentHotDetailDto;
    }

    @Override
    public QueRecentHotDetailDto queRecentDetail(Long teacherId,List<Long> classIds, Long courseId, Long schemeId, Long startTime, Long endTime) {
        if (CollectionUtils.isEmpty(classIds)){
            classIds = classDao.findListByHomeworkArrange(AnyviewSystemUtil.getThisTerm(),teacherId,courseId,schemeId).
                    stream().map(ClassEntity::getId).collect(Collectors.toList());
        }
        if (CollectionUtils.isEmpty(classIds)){
            throw new DataSimpleException("该教师课程作业表未绑定班级");
        }
        //从redis获取数据
        Set<Object> compileOperation = getStuOperation(classIds,schemeId,startTime,endTime,RedisConstants.COMPILE_STRING);
        Set<Object> runOperation = getStuOperation(classIds,schemeId,startTime,endTime,RedisConstants.RUN_STRING);
        Set<Object> debugOperation = getStuOperation(classIds,schemeId,startTime,endTime,RedisConstants.DEBUG_STRING);

        //聚合成Map<QuestionId,count>
        Map<Long, Long> compileOperationMap = compileOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                collect(Collectors.groupingBy(StuOperationInfo::getPid,Collectors.counting()));
        Map<Long, Long> runOperationMap = runOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                collect(Collectors.groupingBy(StuOperationInfo::getPid,Collectors.counting()));
        Map<Long, Long> debugOperationMap = debugOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                collect(Collectors.groupingBy(StuOperationInfo::getPid,Collectors.counting()));
        Map<Long, Long> completeOperationMap = runOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                filter(o -> o.getErrorDataCount()==0).
                collect(Collectors.groupingBy(StuOperationInfo::getPid,Collectors.counting()));
        Map<Long, Integer> errorDataMap = runOperation.stream().
                map(o -> new StuOperationInfo((String) o)).
                filter(o ->  o.getErrorDataCount()!=0).
                collect(Collectors.groupingBy(StuOperationInfo::getPid,Collectors.summingInt(StuOperationInfo::getErrorDataCount)));

        Map<Long, Question> questionMap = questionDao.findBySchemeId(schemeId).stream().collect(Collectors.toMap(Question::getId, q -> q));
        List<QueRecentHotDetailDto.QuestionHotInfo> mostCompleteQue = new LinkedList<>();
        List<QueRecentHotDetailDto.QuestionHotInfo> mostCompileQue = new LinkedList<>();
        List<QueRecentHotDetailDto.QuestionHotInfo> mostRunQue = new LinkedList<>();
        List<QueRecentHotDetailDto.QuestionHotInfo> mostDebugQue = new LinkedList<>();
        List<QueRecentHotDetailDto.QuestionHotInfo> mostErrorDataQue = new LinkedList<>();
        List<QueRecentHotDetailDto.QuestionHotInfo> mostAvgAccumTimeQue = new LinkedList<>();
        questionMap.forEach((qid,question)->{
            if (Objects.nonNull(completeOperationMap.get(qid))) {
                mostCompleteQue.add(new QueRecentHotDetailDto.QuestionHotInfo(question.getId(),question.getName(),completeOperationMap.get(qid).intValue()));
            }

            if (Objects.nonNull(compileOperationMap.get(qid))) {
                mostCompileQue.add(new QueRecentHotDetailDto.QuestionHotInfo(question.getId(),question.getName(),compileOperationMap.get(qid).intValue()));
            }

            if (Objects.nonNull(runOperationMap.get(qid))) {
                mostRunQue.add(new QueRecentHotDetailDto.QuestionHotInfo(question.getId(),question.getName(),runOperationMap.get(qid).intValue()));
            }

            if (Objects.nonNull(debugOperationMap.get(qid))) {
                mostDebugQue.add(new QueRecentHotDetailDto.QuestionHotInfo(question.getId(),question.getName(),debugOperationMap.get(qid).intValue()));
            }

            if (Objects.nonNull(errorDataMap.get(qid))) {
                mostErrorDataQue.add(new QueRecentHotDetailDto.QuestionHotInfo(question.getId(),question.getName(), errorDataMap.get(qid)));
            }
        });

        //存入redis,设置过期时间5小时
        List<QuestionAccumTime> questionAccumTimes;
        Object accumTimeCount = RedisUtil.get(RedisConstants.getAccumTimeCountKey(classIds, schemeId));
        if (accumTimeCount == null) {
            questionAccumTimes = exerciseDao.countAccumTimeByCV(classIds, schemeId).stream().limit(5L).collect(Collectors.toList());
            String questionAccumTimesString = JSON.toJSONString(questionAccumTimes);
            RedisUtil.set(RedisConstants.getAccumTimeCountKey(classIds, schemeId),questionAccumTimesString,RedisConstants.COMMON_CACHE_TIME);
        }else {
            questionAccumTimes = JSON.parseArray((String)accumTimeCount,QuestionAccumTime.class);
        }
        questionAccumTimes.forEach(q-> {
            if (Objects.nonNull(q.getAverageTime())){
            Question question = questionMap.get(q.getPid());
            mostAvgAccumTimeQue.add(new QueRecentHotDetailDto.QuestionHotInfo(question.getId(),question.getName(),q.getAverageTime().intValue()));
            }
        });

        QueRecentHotDetailDto queRecentHotDetailDto = new QueRecentHotDetailDto();
        queRecentHotDetailDto.setMostCompileQuestion(QueRecentHotDetailDto.getMostList(mostCompileQue));
        queRecentHotDetailDto.setMostDebugQuestion(QueRecentHotDetailDto.getMostList(mostDebugQue));
        queRecentHotDetailDto.setMostRunQuestion(QueRecentHotDetailDto.getMostList(mostRunQue));
        queRecentHotDetailDto.setMostErrorDataQuestion(QueRecentHotDetailDto.getMostList(mostErrorDataQue));
        queRecentHotDetailDto.setMostCompleteQuestion(QueRecentHotDetailDto.getMostList(mostCompleteQue));
        queRecentHotDetailDto.setMostAccumTimeQuestion(mostAvgAccumTimeQue);
        return queRecentHotDetailDto;
    }

    @Override
    public Set<Object> getStuOperation(List<Long> classIds, Long schemeId, Long startTime, Long endTime, String operationType){
        Set<Object> operations = new HashSet<>();
        if (RedisConstants.COMPILE_STRING.equals(operationType)){
            classIds.forEach(id-> operations.addAll(RedisUtil.zSetRangeByScore(RedisKeys.getStudentOperationCompileKey(id,schemeId), startTime, endTime)));
        }else if (RedisConstants.RUN_STRING.equals(operationType)){
            classIds.forEach(id-> operations.addAll(RedisUtil.zSetRangeByScore(RedisKeys.getStudentOperationRunKey(id,schemeId), startTime, endTime)));
        }else if (RedisConstants.DEBUG_STRING.equals(operationType)){
            classIds.forEach(id-> operations.addAll(RedisUtil.zSetRangeByScore(RedisKeys.getStudentOperationDebugKey(id,schemeId), startTime, endTime)));
        }
        return operations;
    }


}
