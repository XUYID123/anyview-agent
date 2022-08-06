package com.anyview.exercise.service.impl;

import com.anyview.constants.PracticeEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exercise.dto.LabExerciseListDisplayDto;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.LabExerciseService;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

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

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = labExerciseDao;
    }

    @Override
    public AnyviewPageInfo<SchemeClassDto> getClassDataList(Long teacherId, Long courseId, Long schemeId, String term, Integer proportion, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        List<ClassEntity> classes = classDao.findListByHomeworkArrange(term, teacherId, courseId, schemeId);
        if (classes == null || classes.size() <= 0) {
            throw new DataSimpleException("作业表未关联班级");
        }
        classes = classes.stream().filter(c -> search == null || "".equals(search) || c.getName().contains(search)).collect(Collectors.toList());
        classes.forEach(c -> c.setStudentCount((long) classAndStudentDao.howManyStudents(c.getId())));
        // 获取实验题列表
        List<LabQuestion> questions = labQuestionDao.findBySchemeId(schemeId);
        if (questions == null || questions.size() <= 0) {
            throw new DataSimpleException("没有题目");
        }
        Map<Integer, List<LabQuestion>> chapterQuesMap = questions.stream().collect(Collectors.groupingBy(LabQuestion::getChapter));
        List<Integer> chapterList = chapterQuesMap.keySet().stream().sorted().collect(Collectors.toList());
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
            if (exercises == null || exercises.size() <= 0) {
                continue;
            }
            Map<Long, List<LabExercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(LabExercise::getQuestionId));
            int target = (int) Math.ceil (1.0 * proportion * aClass.getStudentCount() / 100);;
            int passNum = 0;
            List<String> chapters = new LinkedList<>();
            // 各章节
            for (Integer chapter : chapterList) {
                int chapterPassCount = 0;
                // 各题目
                List<LabQuestion> quesList = chapterQuesMap.get(chapter);
                for (LabQuestion question : quesList) {
                    List<LabExercise> list = proExeMap.get(question.getId());
                    if (list == null || list.size() <= 0) {
                        continue;
                    }
                    // 大于目标则加1
                    chapterPassCount += (int) list.stream().filter(e -> e.getExerciseStatus() == 2).count() >= target ? 1 : 0;
                }
                chapters.add(String.valueOf(chapter) + '-' + chapterPassCount + '/' + quesList.size());
                passNum += chapterPassCount;
            }
            SchemeClassDto dto = new SchemeClassDto(aClass.getId(), schemeId, aClass.getName(),
                    Math.toIntExact(aClass.getStudentCount()), String.valueOf(passNum) + '/' + questions.size(),
                    chapters, passNum, chapterList.size());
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
        if (questions == null || questions.size() <= 0) {
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        Map<Integer, List<LabQuestion>> chapterQuesMap = questions.stream().collect(Collectors.groupingBy(LabQuestion::getChapter));
        List<Integer> chapterList = chapterQuesMap.keySet().stream().sorted().collect(Collectors.toList());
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
            simpleFindParams.put("classId", classId);

            List<LabExercise> labExercises = labExerciseDao.simpleFindList(simpleFindParams);
            if (labExercises == null || labExercises.size() <= 0) {
                log.info("班级{}作业表{}没有做题数据", classId, schemeId);
                labExercises = Collections.emptyList();
            }
            // TODO: 自动评分
//            autoScoreUpdate(labExercises, schemeId, classId);
            Map<Long, List<LabExercise>> stuExeMap = labExercises.stream().collect(Collectors.groupingBy(LabExercise::getStudentId));
            // 每个学生该作业表所有的题目直接罗列出来
            // >>因为实验题的题目一般不多，所以就不按照章节来罗列了
            for (Student student : students) {
                // 对每个学生进行总结（每个学生是一行数据）
                List<LabExercise> list = stuExeMap.get(student.getId());
                if (list == null || list.size() <= 0) {
                    log.info("班级{}作业表{}学生{}没有做题数据", classId, schemeId, student.getId());
                    continue;
                }
                Map<Long, LabExercise> proExeMap = list.stream().collect(Collectors.toMap(LabExercise::getQuestionId, e -> e));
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
                        if (labExercise == null) {
                            log.info("班级'{}'作业表'{}'学生'{}'题目'{}'没有做题数据", classId, schemeId, student.getId(), labQuestion.getId());
                            continue;
                        }
                        List<PracticeQuestion> lpqs = practiceQuestionDao.findByLabLqId(labQuestion.getId());
                        for (PracticeQuestion lpq : lpqs) {
                            PracticeQuestionExercise pqe = practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student.getId(), lpq.getId());
                            if (PracticeEnum.ExerciseCorrectEnum.correct.getValue().equals(pqe.getIsCorrect())) {
                                correctNum++;
                            }
                            // 统计练习题提交个数
                            if (pqe.getSubmitTime() != null) {
                                praQuestionSubmitNum++;
                                if (!isSubmit) {
                                    // 已做实验题数量
                                    passNum++;
                                    isSubmit = true;
                                }
                            }
                        }
                        LabScore labScore = labScoreDao.findByLabExerciseIdAndStudentId(labExercise.getId(), student.getId());
                        totalScore += labScore.getScore();
                        labScores.add(labScore);
                        praQuestionPass.add(praQuestionSubmitNum);
                        correctNums.add(correctNum);
                    }
                }
                totalScore /= list.size();
                StuLabScore score = new StuLabScore();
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
        studentDataList.sort(new SortComparator(StuScore.class, sortPropertyName, sortRule, "className"));
        result.setStudentData(PageUtil.toPage(studentDataList, pageNumber, pageSize));
        result.setLabQuestions(resLabQuestionList);
        return result;
    }

    @Override
    public AnyviewPageInfo<SchemeDetailDto> problemDataListOfHomework(Long teacherId, Long courseId, Long schemeId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        return null;
    }

    @Override
    public AnyviewPageInfo<StuExerciseDetail> problemDataListOfStudent(Long teacherId, String term, Long courseId, Long schemeId, Long classId, Long studentId, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        return null;
    }

//    @Override
//    public void autoScoreUpdate(List<Exercise> exercises, Long schemeId, Long classId) {
//        Map<Long, List<Exercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
//        HashMap<String, Long> param = new HashMap<>(2);
//        param.put(ScoreTableDao.PARAM_VID, schemeId);
//        param.put(ScoreTableDao.PARAM_CID, classId);
//        List<ScoreTable> scoreTables = scoreTableDao.findByParams(param);
//        if (scoreTables == null || scoreTables.size() <= 0) {
//            log.info("作业表{}班级{}没有分数表", schemeId, classId);
//            throw new DataSimpleException("该班级、作业表没有分数表");
//        }
//        Integer proportion = scoreTables.get(0).getProcessProportion();
//        List<Exercise> needUpdate = new LinkedList<>();
//        for (List<Exercise> list : proExeMap.values()) {
//            needUpdate.addAll(ExerciseGrader.setup(list).setProcessProportion(proportion).score(list));
//        }
//        for (Exercise exercise : needUpdate) {
//            exerciseDao.updateAllScore(exercise.getEid(), exercise.getProcessScore(), exercise.getQualityScore(), exercise.getScore());
//        }
//    }
}
