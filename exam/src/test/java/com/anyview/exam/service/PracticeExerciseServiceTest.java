package com.anyview.exam.service;

import com.anyview.constants.QuestionEnum;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.ResultDto;
import com.anyview.dto.User;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.exam.service.Impl.PracticeExerciseServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.jupiter.api.Assertions;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.stubbing.OngoingStubbing;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author Makonike
 * @date 2022-07-10 22:30
 **/
@Slf4j
public class PracticeExerciseServiceTest {

    @InjectMocks
    private PracticeExerciseServiceImpl practiceExerciseService;

    @Mock
    private PracticeExerciseDao practiceExerciseDao;

    @Mock
    private PracticeQuestionDao practiceQuestionDao;

    @Mock
    private ClassService classService;

    @Mock
    private SchemeService schemeService;

    @Mock
    private LabPracticeContentDao labPracticeContentDao;

    @Mock
    private LabExerciseDao labExerciseDao;

    @Mock
    private LabScoreDao labScoreDao;

    @Before
    public void initMocks() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void submitForLabTest() {
        UserInfo user = new UserInfo();
        user.setId(1L);
        user.setRoleId(1L);
        PracticeQuestionExercise pqe = new PracticeQuestionExercise();
        pqe.setPracticeQuestionId(1L);
        Long leId = 1L;
        Long lqId = 1L;
        LabPracticeContent lpc = new LabPracticeContent();
        lpc.setFinishTime(new Date(new Date().getTime() + 100000L));
        LabScore ls = new LabScore();
        ls.setId(1L);
        ls.setScore(1);
        ls.setPracticeScore(1);


        Mockito.when(labExerciseDao.findIdByPracticeQuestionAndStudentId(pqe.getPracticeQuestionId(), user.getId())).thenReturn(leId);
        Mockito.when(practiceQuestionDao.findType(pqe.getPracticeQuestionId())).thenReturn(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue());
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), pqe.getPracticeQuestionId())).thenReturn(null);
        Mockito.when(practiceExerciseDao.insertExercise(pqe)).thenReturn(1L);
        Mockito.when(labExerciseDao.findQuestionIdByLabExerciseId(leId)).thenReturn(lqId);
        Mockito.when(labPracticeContentDao.findByPracticeQuestionIdAndLabQuestionId(pqe.getPracticeQuestionId(), lqId)).thenReturn(lpc);
        Mockito.when(labScoreDao.findByLabExerciseIdAndStudentId(leId, user.getId())).thenReturn(ls);

        ResultDto<?> resultDto = practiceExerciseService.submitForLab(user, pqe);
        Assertions.assertEquals(200, resultDto.getCode());
    }


    @Test
    public void getLabPracticeExercisesForOneTest() {
        // 数据预处理
        UserInfo user = new UserInfo();
        user.setId(1L);
        user.setRoleId(3L);
        Long pqId = 1L;
        Long pqId2 = 2L;
        PracticeQuestionExercise exercise = new PracticeQuestionExercise();
        exercise.setPracticeQuestionId(pqId);
        exercise.setStudentId(1L);
        List<ClassEntity> classEntities = new ArrayList<>();
        ClassEntity classEntity = new ClassEntity();
        classEntity.setId(1L);
        classEntities.add(classEntity);
        List<Scheme> schemes = new ArrayList<>();
        Scheme scheme = new Scheme();
        scheme.setId(1L);
        schemes.add(scheme);
        List<Long> schemeIds = new ArrayList<>();
        schemeIds.add(1L);
        // mock
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), pqId)).thenReturn(null);
        Mockito.when(practiceQuestionDao.findType(pqId)).thenReturn(SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue());
        Mockito.when(practiceExerciseDao.insertExercise(exercise)).thenReturn(1L);
        Mockito.when(classService.findByStudentId(1L)).thenReturn(classEntities);
        Mockito.when(schemeService.findByClassId(1L)).thenReturn(schemes);
        Mockito.when(labPracticeContentDao.checkIfHasQuestion(schemeIds, pqId)).thenReturn(1);
        Mockito.when(labPracticeContentDao.checkIfHasQuestion(schemeIds, pqId2)).thenReturn(0);
        // test
        ResultDto<?> labPracticeExercisesForOne = practiceExerciseService.getLabPracticeExercisesForOne(user, pqId);
        Assertions.assertNotEquals(labPracticeExercisesForOne.getData(), null);



        exercise.setPracticeQuestionId(pqId2);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), pqId2)).thenReturn(null);
        Mockito.when(practiceQuestionDao.findType(pqId2)).thenReturn(SchemeEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue());
        Mockito.when(practiceExerciseDao.insertExercise(exercise)).thenReturn(1L);
        labPracticeExercisesForOne = practiceExerciseService.getLabPracticeExercisesForOne(user, pqId2);
        Assertions.assertNull(labPracticeExercisesForOne.getData());
    }
}
