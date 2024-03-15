package com.anyview.exercise.service;

import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.SchemeClassDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.exercise.dto.LabExerciseListDisplayDto;
import com.anyview.exercise.dto.StuLabScore;
import com.anyview.exercise.service.impl.LabExerciseServiceImpl;
import com.anyview.utils.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.jupiter.api.Assertions;
import org.mockito.InjectMocks;

import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.util.*;

/**
 * @author Makonike
 * @date 2022-08-09 17:43
 **/
@Slf4j
@SpringBootTest()
public class LabExerciseServiceTest {

    @InjectMocks
    private LabExerciseServiceImpl labExerciseService;

    @Mock
    private LabExerciseDao labExerciseDao;

    @Mock
    private ClassDao classDao;

    @Mock
    private ClassAndStudentDao classAndStudentDao;

    @Mock
    private LabQuestionDao labQuestionDao;

    @Mock
    private StudentDao studentDao;

    @Mock
    private LabScoreDao labScoreDao;

    @Mock
    private PracticeQuestionDao practiceQuestionDao;

    @Mock
    private PracticeExerciseDao practiceExerciseDao;

    @Mock
    private ScoreTableDao scoreTableDao;

    @Mock
    private LabPracticeContentDao labPracticeContentDao;

    @Mock
    private OptionSelectDao optionSelectDao;

    @Mock
    private CodeContentDao codeContentDao;

    @Mock
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;

    @Before
    public void initMocks() {
        MockitoAnnotations.initMocks(this);
    }

    @Resource
    private CourseArrangeDao courseArrangeDao;

    @org.junit.jupiter.api.Test
    public void test(){
        Long studentId = 6909L;
        System.out.println(courseArrangeDao);
        List<CourseArrange> courseArranges = courseArrangeDao.listCourseArrangeByStudentId(studentId);
        System.out.println(courseArranges);
    }



    @Test
    public void getClassDataListTest() {
        // api params
        Long teacherId = 43L;
        Long courseId = 57L;
        Long schemeId = 451L;
        String term = "2022春";
        Integer proportion = 30;
        // mock init data
        // 班级数据
        List<ClassEntity> classes = new ArrayList<>(2);
        ClassEntity classEntity = new ClassEntity();
        classEntity.setId(32L);
        classEntity.setName("计科19(0)班");
        ClassEntity classEntity1 = new ClassEntity();
        classEntity1.setId(118L);
        classEntity1.setName("测试测验班");
        classes.add(classEntity);
        classes.add(classEntity1);
        // 实验题列表
        List<LabQuestion> questions = new ArrayList<>();
        LabQuestion labQuestion = new LabQuestion();
        labQuestion.setId(2L);
        labQuestion.setChapter(8);
        LabQuestion labQuestion1 = new LabQuestion();
        labQuestion1.setId(4L);
        labQuestion1.setChapter(8);
        questions.add(labQuestion);
        questions.add(labQuestion1);
        // 实验题答案
        Map<String, Object> simpleFindParams = new HashMap<>(5);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);
        simpleFindParams.put("classId", classEntity.getId());
        Map<String, Object> simpleFindParams1 = new HashMap<>(5);
        simpleFindParams1.put("teacherId", teacherId);
        simpleFindParams1.put("term", term);
        simpleFindParams1.put("courseId", courseId);
        simpleFindParams1.put("schemeId", schemeId);
        simpleFindParams1.put("classId", classEntity1.getId());

        List<LabExercise> exercises = new ArrayList<>();
        LabExercise labExercise = new LabExercise();
        labExercise.setClassId(classEntity.getId());
        labExercise.setQuestionId(labQuestion.getId());
        labExercise.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise);
        LabExercise labExercise1 = new LabExercise();
        labExercise1.setClassId(classEntity.getId());
        labExercise1.setQuestionId(labQuestion1.getId());
        labExercise1.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise1);
        LabExercise labExercise2 = new LabExercise();
        labExercise2.setClassId(classEntity.getId());
        labExercise2.setQuestionId(labQuestion.getId());
        labExercise2.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise2);
        LabExercise labExercise3 = new LabExercise();
        labExercise3.setClassId(classEntity.getId());
        labExercise3.setQuestionId(labQuestion1.getId());
        labExercise3.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise3);
        LabExercise labExercise4 = new LabExercise();
        labExercise4.setClassId(classEntity.getId());
        labExercise4.setQuestionId(labQuestion.getId());
        labExercise4.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.notStarted.getValue());
        exercises.add(labExercise4);
        LabExercise labExercise5 = new LabExercise();
        labExercise5.setClassId(classEntity.getId());
        labExercise5.setQuestionId(labQuestion1.getId());
        labExercise5.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise5);

        List<LabExercise> exercises1 = new ArrayList<>();
        LabExercise labExercise6 = new LabExercise();
        labExercise6.setClassId(classEntity1.getId());
        labExercise6.setQuestionId(labQuestion.getId());
        labExercise6.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.notStarted.getValue());
        exercises1.add(labExercise6);
        LabExercise labExercise7 = new LabExercise();
        labExercise7.setClassId(classEntity1.getId());
        labExercise7.setQuestionId(labQuestion1.getId());
        labExercise7.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises1.add(labExercise7);

        Mockito.when(classDao.findListByHomeworkArrange(term, teacherId, courseId, schemeId)).thenReturn(classes);
        Mockito.when(classAndStudentDao.howManyStudents(classEntity.getId())).thenReturn(3);
        Mockito.when(classAndStudentDao.howManyStudents(classEntity1.getId())).thenReturn(1);
        Mockito.when(labQuestionDao.findBySchemeId(schemeId)).thenReturn(questions);
        Mockito.when(labExerciseDao.simpleFindList(simpleFindParams)).thenReturn(exercises);
        Mockito.when(labExerciseDao.simpleFindList(simpleFindParams1)).thenReturn(exercises1);

        // single test
        AnyviewPageInfo<SchemeClassDto> classDataList = labExerciseService.getClassDataList(teacherId, courseId, schemeId, term, proportion, null, null, null, null, null);
        for (SchemeClassDto schemeClassDto : classDataList.getList()) {
            Assertions.assertEquals(questions.size(), schemeClassDto.getAllNumInt());
            if (schemeClassDto.getCid().equals(classEntity1.getId())) {
                Assertions.assertEquals(1, schemeClassDto.getPassNumInt());
                Assertions.assertEquals("1/2", schemeClassDto.getPassNum());
                Assertions.assertEquals(1, schemeClassDto.getStudentAmount());
            }
            if (schemeClassDto.getCid().equals(classEntity.getId())) {
                Assertions.assertEquals(2, schemeClassDto.getPassNumInt());
                Assertions.assertEquals("2/2", schemeClassDto.getPassNum());
                Assertions.assertEquals(3, schemeClassDto.getStudentAmount());
            }
        }
        log.info("PASS");
    }

    @Test
    public void getStudentDataListTest() {
        // api params
        Long teacherId = 43L;
        Long courseId = 57L;
        Long schemeId = 451L;
        String term = "2022春";
        List<Long> classIds = new ArrayList<>();
        classIds.add(32L);
        classIds.add(118L);
        // mock init data
        // 实验题列表
        List<LabQuestion> questions = new ArrayList<>();
        LabQuestion labQuestion = new LabQuestion();
        labQuestion.setId(2L);
        labQuestion.setChapter(8);
        LabQuestion labQuestion1 = new LabQuestion();
        labQuestion1.setId(4L);
        labQuestion1.setChapter(8);
        questions.add(labQuestion);
        questions.add(labQuestion1);
        // 班级数据
        ClassEntity classEntity = new ClassEntity();
        classEntity.setId(32L);
        classEntity.setName("计科19(0)班");
        ClassEntity classEntity1 = new ClassEntity();
        classEntity1.setId(118L);
        classEntity1.setName("测试测验班");
        // 班级信息
        List<Student> students = new ArrayList<>();
        Student student = new Student();
        student.setId(4373L);
        Student student1 = new Student();
        student1.setId(4374L);
        Student student2 = new Student();
        student2.setId(4375L);
        students.add(student);
        students.add(student1);
        students.add(student2);
        List<Student> students1 = new ArrayList<>();
        Student student3 = new Student();
        student3.setId(4376L);
        students1.add(student3);

        // 查找参数
        Map<String, Object> simpleFindParams = new HashMap<>(5);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);
        simpleFindParams.put("classId", classEntity.getId());
        Map<String, Object> simpleFindParams1 = new HashMap<>(5);
        simpleFindParams1.put("teacherId", teacherId);
        simpleFindParams1.put("term", term);
        simpleFindParams1.put("courseId", courseId);
        simpleFindParams1.put("schemeId", schemeId);
        simpleFindParams1.put("classId", classEntity1.getId());
        // 实验题答案
        List<LabExercise> exercises = new ArrayList<>();
        LabExercise labExercise = new LabExercise();
        labExercise.setClassId(classEntity.getId());
        labExercise.setStudentId(student.getId());
        labExercise.setQuestionId(labQuestion.getId());
        labExercise.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise);
        LabExercise labExercise1 = new LabExercise();
        labExercise1.setClassId(classEntity.getId());
        labExercise1.setStudentId(student.getId());
        labExercise1.setQuestionId(labQuestion1.getId());
        labExercise1.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise1);
        LabExercise labExercise2 = new LabExercise();
        labExercise2.setClassId(classEntity.getId());
        labExercise2.setStudentId(student1.getId());
        labExercise2.setQuestionId(labQuestion.getId());
        labExercise2.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise2);
        LabExercise labExercise3 = new LabExercise();
        labExercise3.setClassId(classEntity.getId());
        labExercise3.setStudentId(student1.getId());
        labExercise3.setQuestionId(labQuestion1.getId());
        labExercise3.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise3);
        LabExercise labExercise4 = new LabExercise();
        labExercise4.setClassId(classEntity.getId());
        labExercise4.setStudentId(student2.getId());
        labExercise4.setQuestionId(labQuestion.getId());
        labExercise4.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.notStarted.getValue());
        exercises.add(labExercise4);
        LabExercise labExercise5 = new LabExercise();
        labExercise5.setClassId(classEntity.getId());
        labExercise5.setStudentId(student2.getId());
        labExercise5.setQuestionId(labQuestion1.getId());
        labExercise5.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises.add(labExercise5);

        List<LabExercise> exercises1 = new ArrayList<>();
        LabExercise labExercise6 = new LabExercise();
        labExercise6.setClassId(classEntity1.getId());
        labExercise6.setStudentId(student3.getId());
        labExercise6.setQuestionId(labQuestion.getId());
        labExercise6.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.notStarted.getValue());
        exercises1.add(labExercise6);
        LabExercise labExercise7 = new LabExercise();
        labExercise7.setClassId(classEntity1.getId());
        labExercise7.setStudentId(student3.getId());
        labExercise7.setQuestionId(labQuestion1.getId());
        labExercise7.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
        exercises1.add(labExercise7);
        // 练习题
        List<PracticeQuestion> lpqs = new ArrayList<>();
        PracticeQuestion pq = new PracticeQuestion();
        pq.setId(1975407L);
        PracticeQuestion pq1 = new PracticeQuestion();
        pq1.setId(1975408L);
        lpqs.add(pq);
        lpqs.add(pq1);
        List<PracticeQuestion> lpqs1 = new ArrayList<>();
        PracticeQuestion pq2 = new PracticeQuestion();
        pq2.setId(1975409L);
        lpqs1.add(pq2);
        // 练习题答案
        PracticeQuestionExercise pqe = new PracticeQuestionExercise();
        pqe.setId(121L);
        pqe.setSubmitTime(new Date());
        pqe.setIsCorrect(1);
        PracticeQuestionExercise pqe1 = new PracticeQuestionExercise();
        pqe1.setId(122L);
        pqe1.setSubmitTime(new Date());
        pqe1.setIsCorrect(0);
        PracticeQuestionExercise pqe2 = new PracticeQuestionExercise();
        pqe2.setId(123L);
        pqe2.setSubmitTime(null);
        pqe2.setIsCorrect(0);
        PracticeQuestionExercise pqe3 = new PracticeQuestionExercise();
        pqe3.setId(124L);
        pqe3.setSubmitTime(new Date());
        pqe3.setIsCorrect(1);
        // labScore
        LabScore labScore = new LabScore();
        labScore.setScore(10);
        labScore.setPracticeScore(10);
        // mock func action and return
        Mockito.when(labQuestionDao.findBySchemeId(schemeId)).thenReturn(questions);
        Mockito.when(classDao.find(classIds.get(0))).thenReturn(classEntity);
        Mockito.when(classDao.find(classIds.get(1))).thenReturn(classEntity1);
        Mockito.when(studentDao.findByClassId(classEntity.getId())).thenReturn(students);
        Mockito.when(studentDao.findByClassId(classEntity1.getId())).thenReturn(students1);
        Mockito.when(labExerciseDao.simpleFindList(simpleFindParams)).thenReturn(exercises);
        Mockito.when(labExerciseDao.simpleFindList(simpleFindParams1)).thenReturn(exercises1);
        Mockito.when(practiceQuestionDao.findByLabLqId(labQuestion.getId())).thenReturn(lpqs);
        Mockito.when(practiceQuestionDao.findByLabLqId(labQuestion1.getId())).thenReturn(lpqs1);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student.getId(), pq.getId())).thenReturn(pqe);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student1.getId(), pq.getId())).thenReturn(null);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student2.getId(), pq.getId())).thenReturn(pqe1);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student3.getId(), pq.getId())).thenReturn(pqe2);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student.getId(), pq1.getId())).thenReturn(null);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student1.getId(), pq1.getId())).thenReturn(null);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student2.getId(), pq1.getId())).thenReturn(null);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student3.getId(), pq1.getId())).thenReturn(null);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student.getId(), pq2.getId())).thenReturn(pqe3);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student1.getId(), pq2.getId())).thenReturn(null);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student2.getId(), pq2.getId())).thenReturn(null);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(student3.getId(), pq2.getId())).thenReturn(null);
        Mockito.when(labScoreDao.findByLabExerciseIdAndStudentId(labExercise.getId(), student.getId())).thenReturn(labScore);
        Mockito.when(labScoreDao.findByLabExerciseIdAndStudentId(labExercise1.getId(), student1.getId())).thenReturn(null);
        Mockito.when(labScoreDao.findByLabExerciseIdAndStudentId(labExercise2.getId(), student2.getId())).thenReturn(null);
        Mockito.when(labScoreDao.findByLabExerciseIdAndStudentId(labExercise3.getId(), student3.getId())).thenReturn(null);

        // single test
        LabExerciseListDisplayDto studentDataList = labExerciseService.getStudentDataList(teacherId, term, courseId, schemeId, classIds, null, null, null, null, null);
        for (StuLabScore stuLabScore : studentDataList.getStudentData().getList()) {
            if (Objects.equals(student.getId(), stuLabScore.getSid())) {
                // 只要有一个练习题完成，就算该题实验题已完成
                Assertions.assertEquals(2, stuLabScore.getPassNumInt());
                Assertions.assertEquals(2, stuLabScore.getQuestions().size());
                Assertions.assertEquals(1, stuLabScore.getQuestions().get(0));
                Assertions.assertEquals(1, stuLabScore.getQuestions().get(1));
                Assertions.assertEquals(20.0F, stuLabScore.getTotalScore());
                Assertions.assertEquals(1, stuLabScore.getCorrectNum().get(0));
                Assertions.assertEquals(1, stuLabScore.getCorrectNum().get(1));
            } else if (Objects.equals(student1.getId(), stuLabScore.getSid())) {
                Assertions.assertEquals(0, stuLabScore.getPassNumInt());
                Assertions.assertEquals(0, stuLabScore.getQuestions().get(0));
                Assertions.assertEquals(0, stuLabScore.getQuestions().get(1));
                Assertions.assertEquals(0F, stuLabScore.getTotalScore());
                Assertions.assertEquals(0, stuLabScore.getCorrectNum().get(0));
                Assertions.assertEquals(0, stuLabScore.getCorrectNum().get(1));
            } else if (Objects.equals(student2.getId(), stuLabScore.getSid())) {
                Assertions.assertEquals(1, stuLabScore.getPassNumInt());
                Assertions.assertEquals(1, stuLabScore.getQuestions().get(0));
                Assertions.assertEquals(0, stuLabScore.getQuestions().get(1));
                Assertions.assertEquals(0F, stuLabScore.getTotalScore());
                Assertions.assertEquals(0, stuLabScore.getCorrectNum().get(0));
                Assertions.assertEquals(0, stuLabScore.getCorrectNum().get(1));
            }
        }
    }


    @Resource
    private ExerciseVersionService exerciseVersionService;
    @org.junit.jupiter.api.Test
    public void test1(){

    }

}
