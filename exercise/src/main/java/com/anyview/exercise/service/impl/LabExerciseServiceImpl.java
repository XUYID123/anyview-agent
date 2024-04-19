package com.anyview.exercise.service.impl;

import com.anyview.constants.ExamplanEnum;
import com.anyview.constants.PracticeEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exercise.dto.*;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.LabExerciseService;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.XmlUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.IterableUtils;
import org.apache.commons.collections4.MapUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

import static com.anyview.exercise.util.ExerciseHelper.parseIfNull;

/**
 * @author Makonike
 * @date 2022-08-06 12:51
 **/
@Slf4j
@Service
@Transactional(rollbackFor = {Exception.class, Error.class})
public class LabExerciseServiceImpl extends BaseServiceImpl<Long, LabExercise> implements LabExerciseService {

    @Resource
    private LabExerciseDao labExerciseDao;

    @Resource
    private ClassDao classDao;

    @Resource
    private ClassAndStudentDao classAndStudentDao;

    @Resource
    private LabQuestionDao labQuestionDao;

    @Resource
    private StudentDao studentDao;

    @Resource
    private LabScoreDao labScoreDao;

    @Resource
    private PracticeQuestionDao practiceQuestionDao;

    @Resource
    private PracticeExerciseDao practiceExerciseDao;

    @Resource
    private ScoreTableDao scoreTableDao;

    @Resource
    private LabPracticeContentDao labPracticeContentDao;

    @Resource
    private OptionSelectDao optionSelectDao;

    @Resource
    private CodeContentDao codeContentDao;

    @Resource
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;

    private static final String XML_TAG_EXERCISE_CONTENT = "econtent";

    private static final String XML_TAG_EXERCISE_COMMENT = "ecomment";

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = labExerciseDao;
    }

    @Override
    public AnyviewPageInfo<SchemeClassDto> getClassDataList(Long teacherId, Long courseId, Long schemeId, String term, Integer proportion, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        List<ClassEntity> classes = classDao.findListByHomeworkArrange(term, teacherId, courseId, schemeId);
        if (IterableUtils.isEmpty(classes)) {
            throw new DataSimpleException("作业表未关联班级");
        }
        classes = classes.stream().filter(c -> search == null || "".equals(search) || c.getName().contains(search)).collect(Collectors.toList());
        classes.forEach(c -> c.setStudentCount((long) classAndStudentDao.howManyStudents(c.getId())));
        // 获取实验题列表
        List<LabQuestion> questions = labQuestionDao.findBySchemeId(schemeId);
        if (IterableUtils.isEmpty(questions)) {
            throw new DataSimpleException("没有题目");
        }
        Map<Integer, List<LabQuestion>> chapterQuesMap = questions.stream()
                .collect(Collectors.groupingBy(LabQuestion::getChapter));
        List<Integer> chapterList = chapterQuesMap.keySet().stream()
                .sorted().collect(Collectors.toList());
        // 计算各个班级
        List<SchemeClassDto> schemeClassDs = new LinkedList<>();
        Map<String, Object> simpleFindParams = new HashMap<>(5);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);
        for (ClassEntity aClass : classes) {
            simpleFindParams.put("classId", aClass.getId());
            List<LabExercise> exercises = labExerciseDao.simpleFindList(simpleFindParams);
            if (IterableUtils.isEmpty(exercises)) {
                continue;
            }
            Map<Long, List<LabExercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(LabExercise::getQuestionId));
            int target = (int) Math.ceil(1.0 * proportion * aClass.getStudentCount() / 100);
            int passNum = 0;
            int allNum = 0;
            List<String> chapters = new LinkedList<>();
            // 各章节
            for (Integer chapter : chapterList) {
                int chapterPassCount = 0;
                // 各题目
                List<LabQuestion> quesList = chapterQuesMap.get(chapter);
                allNum += quesList.size();
                for (LabQuestion question : quesList) {
                    List<LabExercise> list = proExeMap.get(question.getId());
                    if (list == null || list.size() <= 0) {
                        continue;
                    }
                    // 大于目标则加1
                    chapterPassCount += (int) list.stream().
                            filter(e -> ExamplanEnum.StudentExamExerciseStatusEnum.
                                    pass.getValue().equals(e.getExerciseStatus())).
                            count() >= target ? 1 : 0;
                }
                chapters.add(String.valueOf(chapter) + '-' + chapterPassCount + '/' + quesList.size());
                passNum += chapterPassCount;
            }
            SchemeClassDto dto = new SchemeClassDto(aClass.getId(), schemeId, aClass.getName(),
                    Math.toIntExact(aClass.getStudentCount()), String.valueOf(passNum) + '/' + questions.size(),
                    chapters, passNum, allNum);
            schemeClassDs.add(dto);
        }
        schemeClassDs.sort(new SortComparator(SchemeClassDto.class, sortPropertyName, sortRule, "className"));
        return PageUtil.toPage(schemeClassDs, pageNumber, pageSize);
    }

    @Override
    public LabExerciseListDisplayDto getStudentDataList(Long teacherId, String term, Long courseId, Long schemeId, List<Long> classIds, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {

        LabExerciseListDisplayDto result = new LabExerciseListDisplayDto();
        result.setCourseId(courseId);
        result.setSchemeId(schemeId);

        List<StuLabScore> studentDataList = new ArrayList<>();
        List<LabQuestion> questions = labQuestionDao.findBySchemeId(schemeId);
        if (IterableUtils.isEmpty(questions)) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        Map<Integer, List<LabQuestion>> chapterQuesMap = questions.stream()
                .collect(Collectors.groupingBy(LabQuestion::getChapter));
        List<Integer> chapterList = chapterQuesMap.keySet()
                .stream()
                .sorted()
                .collect(Collectors.toList());
        // 排序完成的labQuestion
        List<LabQuestion> resLabQuestionList = new ArrayList<>();
        for (Integer chapter : chapterList) {
            List<LabQuestion> quesList = chapterQuesMap.get(chapter);
            resLabQuestionList.addAll(quesList);
        }

        // 简易搜索(只搜索LabExercise)的参数
        Map<String, Object> simpleFindParams = new HashMap<>(5);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);
        Map<Long, List<Long>> praQuesMap = new HashMap<>();
        List<Long> quesIds = questions.stream().map(LabQuestion::getId).collect(Collectors.toList());
        quesIds.forEach(id -> {
            praQuesMap.put(id, practiceQuestionDao.findByLabLqId(id)
                    .stream()
                    .map(PracticeQuestion::getId)
                    .collect(Collectors.toList()));
        });

        for (Long classId : classIds) {
            ClassEntity classEntity = classDao.find(classId);
            List<Student> students = studentDao.findByClassId(classId);
            students = students.stream()
                    // 筛选
                    .filter(s -> search == null || "".equals(search) || classEntity.getName().contains(search) || s.getUsername().contains(search) || s.getName().contains(search))
                    .collect(Collectors.toList());
            // 学生全被过滤，不继续
            if (IterableUtils.isEmpty(students)) {
                continue;
            }
            simpleFindParams.put("classId", classId);

            List<LabExercise> labExercises = labExerciseDao.simpleFindList(simpleFindParams);
            if (IterableUtils.isEmpty(labExercises)) {
                log.info("班级{}作业表{}没有做题数据", classId, schemeId);
                labExercises = Collections.emptyList();
            }
            // TODO: 自动评分
            //autoScoreUpdate(labExercises, schemeId, classId);
            // 每个学生该作业表所有的题目直接罗列出来
            // >>因为实验题的题目一般不多，所以就不按照章节来罗列了
            Map<Long, List<LabExercise>> stuExeMap = labExercises.stream()
                    .collect(Collectors.groupingBy(LabExercise::getStudentId));
            // 一次I/O获取学生的练习题答案
            List<PracticeQuestionExercise> pqes = new ArrayList<>();
            List<LabScore> stuLabScores = new ArrayList<>();
            for (Long quesId : quesIds) {
                pqes.addAll(practiceExerciseDao.findByClassIdAndLabQuestionId(classId, quesId));
                stuLabScores.addAll(labScoreDao.findByClassIdAndLabQuestionId(classId, quesId));
            }
            Map<Long, List<PracticeQuestionExercise>> stuPraExeMap = pqes.stream()
                    .collect(Collectors.groupingBy(PracticeQuestionExercise::getStudentId));
            Map<Long, List<LabScore>> stuScoreMap = stuLabScores.stream()
                    .collect(Collectors.groupingBy(LabScore::getStudentId));
            for (Student student : students) {
                // 对每个学生进行总结（每个学生是一行数据）
                List<LabExercise> list = stuExeMap.get(student.getId());
                if (IterableUtils.isEmpty(list)) {
                    log.info("班级{}作业表{}学生{}没有做题数据", classId, schemeId, student.getId());
                    continue;
                }
                Map<Long, LabExercise> proExeMap = list.stream()
                        .collect(Collectors.toMap(LabExercise::getQuestionId, e -> e));
                Map<Long, LabScore> proScoreMap = null;
                if (!IterableUtils.isEmpty(stuScoreMap.get(student.getId()))) {
                    proScoreMap = stuScoreMap.get(student.getId())
                        .stream()
                        .distinct()
                        .collect(Collectors.toMap(
                                LabScore::getLabExerciseId,
                                e -> e,
                                BinaryOperator.maxBy(
                                        (o1, o2) -> o1.getCreateTime().before(o2.getCreateTime()) ? 0 : -1)));
                }
                List<Integer> praQuestionPass = new ArrayList<>();
                // 实时计算的总分：所有实验题分数综合/完成题数
                Float totalScore = 0F;
                // 已做题数，只要其中有一个练习题完成了，说明这道实验题已完成
                int passNum = 0;
                // 分数
                List<LabScore> labScores = new ArrayList<>();
                // 批改数量
                List<Integer> correctNums = new ArrayList<>();
                for (Integer chapter : chapterList) {
                    List<LabQuestion> quesList = chapterQuesMap.get(chapter);
                    for (LabQuestion labQuestion : quesList) {
                        // 练习题批改数量
                        int correctNum = 0;
                        // 是否已完成
                        boolean isSubmit = false;
                        int praQuestionSubmitNum = 0;
                        LabExercise labExercise = proExeMap.get(labQuestion.getId());
                        if (Objects.isNull(labExercise)) {
                            log.info("班级'{}'作业表'{}'学生'{}'题目'{}'没有做题数据", classId, schemeId, student.getId(), labQuestion.getId());
                            continue;
                        }
                        //通过实验题id获取练习题id
                        List<Long> pqIds = praQuesMap.get(labQuestion.getId());
                        if (!IterableUtils.isEmpty(stuPraExeMap.get(student.getId()))) {
                            Map<Long, PracticeQuestionExercise> stuPra = stuPraExeMap
                                    .get(student.getId())
                                    .stream()
                                    .filter(Objects::nonNull)
                                    .collect(Collectors.toMap(PracticeQuestionExercise::getPracticeQuestionId, e -> e));
                            for (Long pqId : pqIds) {
                                // DONE: 一次将所有的数据搜索出来，进行整理。减少mysql I/O
                                PracticeQuestionExercise pqe = stuPra.getOrDefault(pqId, null);
                                if (Objects.isNull(pqe) || pqe.getSubmitTime() == null) {
                                    continue;
                                }
                                if (PracticeEnum.ExerciseCorrectEnum.correct.getValue().equals(pqe.getIsCorrect())) {
                                    correctNum++;
                                }
                                // 统计练习题提交个数
                                if (Objects.nonNull(pqe.getSubmitTime())) {
                                    praQuestionSubmitNum++;
                                    if (!isSubmit) {
                                        // 已做实验题数量
                                        passNum++;
                                        isSubmit = true;
                                    }
                                }
                            }
                        }
                        // DONE: 初始化labScore
                        LabScore labScore = null;
                        if (proScoreMap != null) {
                            labScore = proScoreMap.get(labExercise.getId());
                        }
                        if (Objects.isNull(labScore)) {
                            labScore = new LabScore();
                            labScore.init(labExercise.getId(), student.getId());
                            labScoreDao.insert(labScore);
                        }
                        totalScore += labScore.getScore();
                        totalScore += labScore.getPracticeScore();
                        labScores.add(labScore);
                        praQuestionPass.add(praQuestionSubmitNum);
                        correctNums.add(correctNum);
                    }
                }
                StuLabScore score = new StuLabScore();
                score.setScore(totalScore);
                totalScore /= list.size();
                score.setSid(student.getId());
                score.setCid(classId);
                score.setClassName(classEntity.getName());
                score.setUsername(student.getUsername());
                score.setName(student.getName());
                score.setSex(student.getSex());
                score.setLabScore(labScores);
                score.setPassNumInt(passNum);
                score.setCorrectNum(correctNums);
                score.setQuestions(praQuestionPass);
                score.setTotalScore(totalScore);
                studentDataList.add(score);
            }
        }
        studentDataList.sort(new SortComparator(StuLabScore.class, sortPropertyName, sortRule, "className"));
        result.setStudentData(PageUtil.toPage(studentDataList, pageNumber, pageSize));
        result.setLabQuestions(resLabQuestionList);
        return result;
    }

    @Override
    public AnyviewPageInfo<LabSchemeCorrectDisplayDto> getQuestionDataListForTeacher(Long teacherId, Long courseId, Long schemeId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        // return questionData and finishPerson
        List<LabSchemeCorrectDisplayDto> result = new ArrayList<>();

        List<LabQuestion> questions = labQuestionDao.findBySchemeId(schemeId);
        if (IterableUtils.isEmpty(questions)) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        // 筛选
        questions = questions
                .stream()
                .filter(q -> search == null || "".equals(search) || q.getName().contains(search) || q.getRemark().contains(search))
                .collect(Collectors.toList());

        Map<String, Object> simpleFindParams = new HashMap<>(4);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);

        List<LabExercise> exercises = labExerciseDao.simpleFindList(simpleFindParams);
        if (IterableUtils.isEmpty(exercises)) {
            log.info("{}教师{}课程{}作业表{}没有做题数据", term, teacherId, courseId, schemeId);
            throw new DataSimpleException("该作业表没有生成做题数据");
        }
        Map<Long, List<LabExercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(LabExercise::getQuestionId));
        // 模板，用于记录合集
        Set<String> set = new HashSet<>();
        Map<String, Integer> praFinishNum = new HashMap<>(15);
        // 首次获取合集
        for (LabQuestion question : questions) {
            List<PracticeQuestion> lpq = practiceQuestionDao.findByLabLqId(question.getId());
            set.addAll(lpq.stream().map(PracticeQuestion::getRemark).collect(Collectors.toSet()));
        }
        set.stream().sorted().forEach(e -> praFinishNum.put(e, -1));

        for (LabQuestion question : questions) {
            LabSchemeCorrectDisplayDto res = new LabSchemeCorrectDisplayDto();
            res.setLabQuestion(question);
            // 代表每道练习题完成人数，如果不存在该练习题，则为-1
            Map<String, Integer> praMap = copyMap(praFinishNum);
            // 代表练习题对应的id
            Map<String, Long> praIdMap = new HashMap<>(15);

            List<LabExercise> exerciseList = proExeMap.get(question.getId());
            if (IterableUtils.isEmpty(exerciseList)) {
                log.info("{}教师{}课程{}作业表{}题目{}没有做题数据", term, teacherId, courseId, schemeId, question.getId());
                continue;
            }
            // TODO: 暂时留着，实验题通过人数
            long passNum = exerciseList.stream().filter(e -> e.getExerciseStatus() == 2).count();
            // 每个同学只要完成了一道实验题中的一道练习题，那么代表他完成了该实验题
            int praPassNum = 0;
            List<PracticeQuestion> pqs = practiceQuestionDao.findByLabLqId(question.getId());
            for (PracticeQuestion pq : pqs) {
                // 每道练习题完成数目
                praMap.put(pq.getRemark(), practiceExerciseDao.countFinishNumByPracticeQuestionId(pq.getId()));
                praIdMap.put(pq.getRemark(), pq.getId());
            }
            // 遍历每一个同学，如果其中有一道练习题完成就说明该题完成，跳过继续下一个同学
            for (LabExercise labExercise : exerciseList) {
                // TODO: 优化
                for (PracticeQuestion pq : pqs) {
                    PracticeQuestionExercise pqe = practiceExerciseDao.
                            findByStudentIdAndPracticeQuestionId(
                                    labExercise.getStudentId(), pq.getId());
                    if (pqe != null && pqe.getSubmitTime() != null) {
                        praPassNum++;
                        break;
                    }
                }
            }
            res.setQuestionName(question.getName());
            res.setQuestionId(question.getId());
            res.setRemark(question.getRemark());
            res.setDifficulty(question.getDifficulty());
            res.setPracticeFinishNum(praMap);
            res.setPraPassNum(praPassNum);
            res.setPassNum(Long.valueOf(passNum).intValue());
            res.setPracticeIds(praIdMap);
            result.add(res);
        }
        result.sort(new SortComparator(LabSchemeCorrectDisplayDto.class, sortPropertyName, sortRule, "questionName"));
        return PageUtil.toPage(result, pageNumber, pageSize);
    }

    private Map<String, Integer> copyMap(Map<String, Integer> src) {
        if (MapUtils.isEmpty(src)) {
            return src;
        }
        Map<String, Integer> dst = new HashMap<>(src.size());
        dst.putAll(src);
        return dst;
    }

    @Override
    public AnyviewPageInfo<StuExerciseDetail> getQuestionDataListForStudent(Long teacherId, String term, Long courseId, Long schemeId, Long classId, Long studentId, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        return null;
    }

    @Override
    public Map<String, Object> problemDataAvg(Long teacherId, Long courseId, Long schemeId, String term, Long problemId, Long classId) {
        Map<String, Object> simpleFindParams = new HashMap<>(5);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);
        simpleFindParams.put("questionId", problemId);
        // 简易查找LabExercise
        List<LabExercise> exercises = labExerciseDao.simpleFindList(simpleFindParams);
        if (IterableUtils.isEmpty(exercises)) {
            log.info("学期{}教师{}作业表{}班级{}题目{}没有做题数据", term, teacherId, schemeId, classId, problemId);
        }
        // 计算数据
        return toCountExercises(exercises);
    }

    @Override
    public AnyviewPageInfo<LabExerciseDetail> getStudentDataListForQuestion(Long teacherId, Long courseId, Long schemeId, Long problemId, Long classId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        if (Objects.isNull(classId)) {
            throw new DataSimpleException("未选班级");
        }
        List<Student> students = studentDao.findByClassId(classId);
        if (IterableUtils.isEmpty(students)) {
            log.info("班级{}没有学生", classId);
            throw new DataSimpleException("该班级没有学生");
        }
        Map<String, Object> simpleFindParams = new HashMap<>(6);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);
        simpleFindParams.put("questionId", problemId);
        simpleFindParams.put("classId", classId);
        List<LabExercise> exercises = labExerciseDao.simpleFindList(simpleFindParams);
        if (IterableUtils.isEmpty(exercises)) {
            log.info("学期{}教师{}作业表{}班级{}题目{}没有做题数据", term, teacherId, schemeId, classId, problemId);
            throw new DataSimpleException("该题目没有数据");
        }
        // 对这道题进行自动评分
//        autoScoreUpdate(exercises, schemeId, classId);
        // 筛选
        Map<Long, Student> studentMap = students.stream()
                .filter(s -> search == null || "".equals(search)
                        || (s.getUsername().contains(search)
                        || s.getName().contains(search)))
                .collect(Collectors.toMap(Student::getId, s -> s));
        Map<Long, LabExercise> exerciseMap = exercises.stream().collect(Collectors.toMap(LabExercise::getStudentId, e -> e));
        ClassEntity classEntity = classDao.find(classId);
        List<LabExerciseDetail> result = new LinkedList<>();
//        Map<String, Object> param = new HashMap<>(3);
//        param.put(ScoreTableDao.PARAM_VID, schemeId);
//        param.put(ScoreTableDao.PARAM_CID, classId);
        for (Long studentId : studentMap.keySet()) {
            Student student = studentMap.get(studentId);
            LabExercise labExercise = exerciseMap.get(studentId);
            if (Objects.isNull(labExercise)) {
                log.info("学期{}教师{}作业表{}班级{}题目{}学生{}没有做题数据", term, teacherId, schemeId, classId, problemId, student.getId());
                continue;
            }
//            param.put(ScoreTableDao.PARAM_SID, studentId);
//            List<ScoreTable> scoreList = scoreTableDao.findByParams(param);
//            if (scoreList.size() <= 0) {
//                continue;
//            }
            List<CodeContent> codeContents = codeContentDao.queryAllCodeContentByLabExerciseId(labExercise.getId());
//            ScoreTable scoreTable = scoreList.get(0);

            LabExerciseDetail led = new LabExerciseDetail();
            BeanUtils.copyProperties(labExercise, led);
            led.setEid(labExercise.getId());
            led.setClassName(classEntity.getName());
            led.setUsername(student.getUsername());
            led.setStudentId(student.getId());
            led.setName(student.getName());
            led.setSex(student.getSex());
            led.setExerciseStatus(labExercise.getExerciseStatus());
            for (CodeContent codeContent : codeContents) {
                codeContent.setEContent(XmlUtil.getContent(codeContent.getEContent(), XML_TAG_EXERCISE_CONTENT));
            }
            led.setContentList(codeContents);
            led.setComment(XmlUtil.getContent(labExercise.getExerciseComment(), XML_TAG_EXERCISE_COMMENT));
            // 在这道题的编程分
//            float score = (labExercise.getQualityScore() * (100 - scoreTable.getProcessProportion()) + labExercise.getProcessScore() * scoreTable.getProcessProportion()) / 100;
//            led.setProgramScore(score);
            // 2:在score table已被评分，不可再评分
            led.setQualityReadOnly(parseIfNull(labExercise.getManualQualityScore(), 0) == 2 ? 0 : 1);
            led.setProcessReadOnly(parseIfNull(labExercise.getManualProcessScore(), 0) == 2 ? 0 : 1);
            result.add(led);
        }
        result.sort(new SortComparator(LabExerciseDetail.class, sortPropertyName, sortRule, "className"));
        return PageUtil.toPage(result, pageNumber, pageSize);
    }

    @Override
    public LabPracticeCorrectDisplayDto getLabPracticeCorrectInfo(Long labQuestionId, Long classId) {
        LabPracticeCorrectDisplayDto result = new LabPracticeCorrectDisplayDto();
        List<LabPracticeContent> contents = labPracticeContentDao.findByLabQuestionId(labQuestionId);
        for (LabPracticeContent content : contents) {
            PracticeQuestionListDto pqld = new PracticeQuestionListDto();
            PracticeQuestion pq = practiceQuestionDao.find(content.getPracticeQuestionId());
            if (Objects.nonNull(pq)) {
                pq.setOptionSelects(getOptionSelectList(content.getPracticeQuestionId()));
                pqld.setType(pq.getType());
                pqld.setPracticeQuestion(pq);
                // 添加题目解析
                addSolution(pqld, content.getPracticeQuestionId());
            }
            content.setPqd(pqld);
        }
        result.setContentList(contents);
        result.setStudentDataList(studentDao.findByClassId(classId));
        return result;
    }

    /**
     * 添加题目解析
     *
     * @param pqld 传输数据dto
     * @param pqId 练习题id
     */
    private void addSolution(PracticeQuestionListDto pqld, Long pqId) {
        ObjectMapper objectMapper = new ObjectMapper();
        // 添加答案解析
        Map<String, Object> params = Collections.singletonMap("practiceQuestionId", pqId);
        List<PracticeQuestionSolution> practiceQuestionSolutions = practiceQuestionSolutionDao.findByParams(params);
        if (practiceQuestionSolutions != null && practiceQuestionSolutions.size() > 0) {
            PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
            pqld.setSolutionContent("");
            String solutionContent = practiceQuestionSolution.getSolutionContent();
            if (Objects.nonNull(solutionContent) && !"null".equals(solutionContent) && !"[]".equals(solutionContent)) {
                pqld.setSolutionContent(solutionContent);
            }
            List<Boolean> studentSolutions = new ArrayList<>();
            try {
                // 将json string转为object
                // 选择题才转
                if (practiceQuestionSolution.getOptionSolutionJson() != null) {
                    studentSolutions = objectMapper.readValue(practiceQuestionSolution.getOptionSolutionJson(), List.class);
                }
                pqld.setOptionSolution(studentSolutions);
            } catch (JsonProcessingException ex) {
                log.warn(">> json格式转换obj失败！ > practiceQuestionId:{} > optionSolutionJson:{}"
                        , pqld.getPracticeQuestion().getId()
                        , practiceQuestionSolution.getOptionSolutionJson());
            }
        } else {
            pqld.setSolutionContent("");
            pqld.setOptionSolution(new ArrayList<>());
        }
    }


    private List<OptionSelect> getOptionSelectList(Long pqId) {
        List<OptionSelect> os = optionSelectDao.findListByLabPracticeQuestionId(pqId);
        os.sort(Comparator.comparingInt(OptionSelect::getOrder));
        return os;
    }

    @Override
    public LabPracticeCorrectDto getLabPracticeCorrect(UserInfo userInfo, Long schemeId, Long studentId, Long labQuestionId) {
        LabPracticeCorrectDto result = new LabPracticeCorrectDto();
        LabExercise labExercise = labExerciseDao.findByLabQuestionIdAndStudentId(schemeId, labQuestionId, studentId);
        List<LabPracticeContent> contents = labPracticeContentDao.findByLabQuestionId(labQuestionId);
        for (LabPracticeContent content : contents) {
            PracticeQuestionExercise pqe = practiceExerciseDao.findByStudentIdAndPracticeQuestionId(studentId, content.getPracticeQuestionId());
            pqe.setIsTempSaved(pqe.getSubmitTime() == null);
            content.setPqe(pqe);
        }
        result.setContentList(contents);
        LabScore labScore = labScoreDao.findByLabExerciseIdAndStudentId(labExercise.getId(), studentId);
        // 批改的时候懒加载
        if (Objects.isNull(labScore)) {
            labScore = new LabScore();
            labScore.init(labExercise.getId(), studentId);
            labScoreDao.insert(labScore);
        }
        result.setLabScore(labScore);
        return result;
    }

    /**
     * 纯抄的，有空改进下
     *
     * @param exercises 素材
     * @return 分析数据
     */
    private Map<String, Object> toCountExercises(List<LabExercise> exercises) {
        HashMap<String, Object> resMap = new HashMap<>(18);
        if (IterableUtils.isEmpty(exercises)) {
            resMap.put("passNum", 0);
            resMap.put("compRightAvg", 0.0);
            resMap.put("compErrorAvg", 0.0);
            resMap.put("runRightAvg", 0.0);
            resMap.put("runErrorAvg", 0.0);
            resMap.put("accumTimeAvg", 0.0);

            resMap.put("passNum", 0);
            resMap.put("allCompRightAvg", 0.0);
            resMap.put("allCompErrorAvg", 0.0);
            resMap.put("allRunRightAvg", 0.0);
            resMap.put("allRunErrorAvg", 0.0);
            resMap.put("allAccumTimeAvg", 0.0);
        }
        // 通过
        List<LabExercise> passExercises = exercises.stream().filter(e -> e.getExerciseStatus() == 2).collect(Collectors.toList());
        int passNum = passExercises.size();
        resMap.put("passNum", passNum);
        resMap.put("compRightAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getCmpRightCount() != null).mapToInt(LabExercise::getCmpRightCount).sum() * 1f / passNum);
        resMap.put("compErrorAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getCmpErrorCount() != null).mapToInt(LabExercise::getCmpErrorCount).sum() * 1f / passNum);
        resMap.put("runRightAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getRunRightCount() != null).mapToInt(LabExercise::getRunRightCount).sum() * 1f / passNum);
        resMap.put("runErrorAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getRunErrorCount() != null).mapToInt(LabExercise::getRunErrorCount).sum() * 1f / passNum);
        resMap.put("accumTimeAvg", passNum == 0 ? 0 : passExercises.stream().filter(e -> e.getAccumTime() != null).mapToLong(LabExercise::getAccumTime).sum() / passNum);
        // 总的
        int allSize = exercises.size();
        resMap.put("passNum", passNum);
        resMap.put("allCompRightAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getCmpRightCount() != null).mapToInt(LabExercise::getCmpRightCount).sum() * 1f / allSize);
        resMap.put("allCompErrorAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getCmpErrorCount() != null).mapToInt(LabExercise::getCmpErrorCount).sum() * 1f / allSize);
        resMap.put("allRunRightAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getRunRightCount() != null).mapToInt(LabExercise::getRunRightCount).sum() * 1f / allSize);
        resMap.put("allRunErrorAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getRunErrorCount() != null).mapToInt(LabExercise::getRunErrorCount).sum() * 1f / allSize);
        resMap.put("allAccumTimeAvg", passNum == 0 ? 0 : exercises.stream().filter(e -> e.getAccumTime() != null).mapToLong(LabExercise::getAccumTime).sum() / allSize);
        return resMap;
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> updatePracticeScore(UserInfo user, PracticeScoreDto psd) {
        PracticeQuestionExercise practiceExercise = practiceExerciseDao.simpleFindByStudentIdAndPracticeQuestionId(
                psd.getStudentId(), psd.getPracticeQuestionId());
        LabPracticeContent pc = labPracticeContentDao.findByPracticeQuestionId(psd.getPracticeQuestionId());

        // 缺交练习，这种情况和测验缺考差不多 || 只暂存未保存
        if (Objects.isNull(practiceExercise) || practiceExercise.getSubmitTime() == null) {
            return ResultDto.buildSimpleErrorMessage("该学生缺交练习，无法赋分!");
        }
        if (Objects.isNull(psd.getScore())) {
            psd.setScore(0);
        }
        // 分值小于0或超过题目最大分值
        if (psd.getScore() < 0 || psd.getScore() > pc.getPoint()) {
            return ResultDto.buildSimpleErrorMessage("评分失败，所赋分值不合理!");
        }
        LabScore labScore = labScoreDao.findByLabExerciseIdAndStudentId(psd.getLabExerciseId(), psd.getStudentId());

        // 已批改的话先把原有批改分值减去
        if (PracticeEnum.ExerciseCorrectEnum.correct.getValue().equals(practiceExercise.getIsCorrect())) {
            labScore.setPracticeScore(labScore.getPracticeScore() - practiceExercise.getScore());
        }
        practiceExercise.setScore(psd.getScore());
        practiceExercise.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.correct.getValue());
        practiceExercise.setCorrectTime(new Date());
        // 修改总分数记录
        labScore.setPracticeScore(labScore.getPracticeScore() + psd.getScore());
        labScore.setUpdateTime(new Date());
        labScore.setUpdatePersonId(user.getId());
        labScore.setUpdatePersonRoleId(user.getRoleId().intValue());
        labScoreDao.update(labScore);
        boolean isCorrectSuccessfully = practiceExerciseDao.updateEvaluateResult(practiceExercise);
        if (isCorrectSuccessfully) {
            log.info("修改学生'{}':题目'{}'为'{}'分成功！", psd.getStudentId()
                    , psd.getPracticeQuestionId()
                    , practiceExercise.getScore());
            return ResultDto.buildSuccessMessage("修改成功！");
        }
        return ResultDto.buildSimpleErrorMessage("修改失败，请联系管理员！");
    }

    @Override
    public List<VisualDto<Integer, Integer>> visualScheme(Long schemeId, List<Long> classIds, int proportion) {
        List<VisualDto<Integer, Integer>> dtos = new LinkedList<>();
        //题目
        List<LabQuestion> questions = labQuestionDao.findBySchemeId(schemeId);
        if (questions == null || questions.size() <= 0) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        //按章节划分
        Map<Integer,List<LabQuestion>> chaQueMap = questions.stream().collect(Collectors.groupingBy(LabQuestion::getChapter));
        //做题数据
        List<LabExercise> exercises = new LinkedList<>();
        //总人数
        int num = 0;
        for(Long classId : classIds){
            //查找的参数
            Map<String, Object> simpleFindParams = new HashMap<>(5);
            simpleFindParams.put("classId", classId);
            simpleFindParams.put("schemeId", schemeId);
            List<LabExercise> exerciseList = labExerciseDao.simpleFindList(simpleFindParams);
            if (exerciseList == null || exerciseList.size() <= 0){
                log.info("作业表{}班级{}没有做题数据", schemeId, classId);
                continue;
            }
            exercises.addAll(exerciseList);
            num += classAndStudentDao.howManyStudents(classId);
        }
        //目标人数
        int target = num * proportion/100;
        //做题数据按题目分类
        Map<Long, List<LabExercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(LabExercise::getQuestionId));
        for (Integer chapter : chaQueMap.keySet()){
            List<LabQuestion> questionList = chaQueMap.get(chapter);
            int chaPast = 0;
            for (LabQuestion question : questionList){
                List<LabExercise> exerciseList = proExeMap.get(question.getId());
                if (exerciseList == null || exerciseList.size() <= 0){
                    log.info("作业表{}题目{}没有做题数据",schemeId,question.getId());
                    continue;
                }
                chaPast += (int)exerciseList.stream().filter(e->ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(e.getExerciseStatus())).count() >= target ? 1 : 0;
            }
            dtos.add(new VisualDto<>(chapter,"第" + chapter + "章",chaPast,questionList.size()));
        }
        dtos.sort(new SortComparator(VisualDto.class,"id"));
        return dtos;
    }
}
