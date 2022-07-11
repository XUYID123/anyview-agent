package com.anyview.exam.service;

import com.anyview.constants.SchemeEnum;
import com.anyview.dao.LabPracticeContentDao;
import com.anyview.dao.PracticeExerciseDao;
import com.anyview.dao.PracticeQuestionDao;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.entity.Scheme;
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

import java.util.ArrayList;
import java.util.List;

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

    @Mock
    private ClassService classService;

    @Mock
    private SchemeService schemeService;

    @Mock
    private LabPracticeContentDao labPracticeContentDao;

    @Before
    public void initMocks() {
        MockitoAnnotations.initMocks(this);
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
