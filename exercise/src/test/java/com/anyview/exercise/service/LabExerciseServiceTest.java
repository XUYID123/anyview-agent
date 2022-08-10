package com.anyview.exercise.service;

import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.SchemeClassDto;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.LabExercise;
import com.anyview.entity.LabQuestion;
import com.anyview.exercise.service.impl.LabExerciseServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.jupiter.api.Assertions;
import org.mockito.InjectMocks;

import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Makonike
 * @date 2022-08-09 17:43
 **/
@Slf4j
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

}
