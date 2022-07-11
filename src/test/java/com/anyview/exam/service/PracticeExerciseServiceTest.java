package com.anyview.exam.service;

import com.anyview.constants.SchemeEnum;
import com.anyview.dao.PracticeExerciseDao;
import com.anyview.dao.PracticeQuestionDao;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.exam.service.Impl.PracticeExerciseServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.jupiter.api.Assertions;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * @author Makonike
 * @date 2022-07-10 22:30
 **/
@Slf4j
@SpringBootTest
public class PracticeExerciseServiceTest {

    @InjectMocks
    private PracticeExerciseServiceImpl practiceExerciseService;

    @Mock
    private PracticeExerciseDao practiceExerciseDao;

    @Mock
    private PracticeQuestionDao practiceQuestionDao;

    @Before
    public void initMocks() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void getLabPracticeExercisesForOneTest() {
        UserInfo user = new UserInfo();
        user.setId(1L);
        user.setRoleId(3L);
        Long pqId = 1L;
        Long pqId2 = 2L;
        PracticeQuestionExercise exercise = new PracticeQuestionExercise();
        exercise.setPracticeQuestionId(pqId);
        exercise.setStudentId(1L);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), pqId)).thenReturn(null);
        Mockito.when(practiceQuestionDao.findType(pqId)).thenReturn(SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue());
        Mockito.when(practiceExerciseDao.insertExercise(exercise)).thenReturn(1L);
        ResultDto<?> labPracticeExercisesForOne = practiceExerciseService.getLabPracticeExercisesForOne(user, pqId);
        Assertions.assertNotEquals(labPracticeExercisesForOne.getData(), null);
        exercise.setPracticeQuestionId(pqId2);
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), pqId2)).thenReturn(null);
        Mockito.when(practiceQuestionDao.findType(pqId2)).thenReturn(SchemeEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue());
        Mockito.when(practiceExerciseDao.insertExercise(exercise)).thenReturn(1L);
        labPracticeExercisesForOne = practiceExerciseService.getLabPracticeExercisesForOne(user, pqId2);
        Assertions.assertNotEquals(labPracticeExercisesForOne.getData(), null);
    }
}
