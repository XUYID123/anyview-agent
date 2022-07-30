package com.anyview.exam.service;

import com.anyview.constants.PracticeEnum;
import com.anyview.dao.*;
import com.anyview.dto.ClassSelectDto;
import com.anyview.dto.PracticeQuestionInfo;
import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.exam.service.Impl.ClassServiceImpl;
import com.anyview.exam.service.Impl.PracticeExerciseServiceImpl;
import com.anyview.exam.service.Impl.PracticeQuestionServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.jupiter.api.Assertions;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.*;

/**
 * @author Makonike
 * @date 2022-07-29 21:42
 **/
@Slf4j
@RunWith(MockitoJUnitRunner.class)
public class PracticeExerciseServiceTest {

    @InjectMocks
    private PracticeExerciseServiceImpl practiceExerciseService;

    @Mock
    private PracticeExerciseScoreDao practiceExerciseScoreDao;

    @Mock
    private PracticeExerciseDao practiceExerciseDao;

    @Mock
    private PracticeDao practiceDao;

    @Mock
    private PracticeQuestionServiceImpl practiceQuestionService;

    @Mock
    private ClassServiceImpl classService;

    @Mock
    private ClassDao classDao;

    @Mock
    private PracticeContentDao practiceContentDao;

    @Mock
    private PracticeQuestionDao practiceQuestionDao;

    @Before
    public void initMocks() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void submitTest() {
        Long practiceId = 1L;
        Long practiceId2 = 2L;
        List<PracticeQuestionExercise> pqes = new ArrayList<>();
        PracticeQuestionExercise pqe1 = new PracticeQuestionExercise();
        pqe1.setId(1L);
        PracticeQuestionExercise pqe2 = new PracticeQuestionExercise();
        pqe2.setId(2L);
        PracticeQuestionExercise pqe3 = new PracticeQuestionExercise();
        pqe3.setId(3L);
        pqes.add(pqe1);
        pqes.add(pqe2);
        pqes.add(pqe3);
        Long studentId = 1L;
        Map<String, Object> params = new HashMap<>();
        params.put("id", practiceId);
        List<Practice> resP = new ArrayList<>();
        Practice p = new Practice();
        p.setId(1L);
        p.setStatus(PracticeEnum.PracticeStatusEnum.starting.getValue());
        p.setName("testPracticeName");
        p.setCourseName("testCourseName");
        Date d = new Date(new Date().getTime() + 100000L);
        p.setFinishTime(d);
        resP.add(p);
        List<ClassSelectDto> csd = new ArrayList<>();
        ClassSelectDto cs = new ClassSelectDto();
        cs.setClassId(1L);
        cs.setClassName("testClassName");
        csd.add(cs);
        PracticeExerciseScore pes = new PracticeExerciseScore();
        pes.setId(1L);
        List<PracticeQuestionExercise> selectList = new ArrayList<>();
        PracticeQuestionExercise sl = new PracticeQuestionExercise();
        PracticeContent pc = new PracticeContent();
        pc.setId(1L);
        pc.setPracticeQuestionId(1L);
        sl.setId(1L);
        sl.setPracticeContent(pc);
        selectList.add(sl);
        List<PracticeContent> pcs = new ArrayList<>();
        pcs.add(pc);
        PracticeQuestion pq = new PracticeQuestion();
        pq.setOptionsJson("[true,false,false,false]");
        List<PracticeQuestionListDto> pql = new ArrayList<>();
        PracticeQuestionListDto pqld = new PracticeQuestionListDto();
        pqld.setPracticeQuestion(pq);
        pql.add(pqld);
        PracticeQuestionInfo pqi = new PracticeQuestionInfo();
        pqi.setPracticeQuestionList(pql);


        Mockito.when(practiceDao.findByParams(params)).thenReturn(resP);
        Mockito.when(classService.getByPracticeId(practiceId)).thenReturn(csd);
        Mockito.when(practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, studentId)).thenReturn(pes);
        Mockito.when(practiceExerciseDao.selectList(practiceId, studentId)).thenReturn(selectList);
        Mockito.when(practiceQuestionService.getById(practiceId, false)).thenReturn(pqi);
        Mockito.when(practiceExerciseDao.updatePracticeExercise(sl)).thenReturn(null);

        ResultDto<?> submit = practiceExerciseService.submit(practiceId, pqes, studentId);
        Assertions.assertEquals("提交成功！", submit.getMessage());
        submit = practiceExerciseService.submit(practiceId2, pqes, studentId);
        Assertions.assertEquals("找不到该练习！", submit.getMessage());
        p.setStatus(PracticeEnum.PracticeStatusEnum.notStarted.getValue());
        submit = practiceExerciseService.submit(practiceId, pqes, studentId);
        Assertions.assertEquals("练习未开始！", submit.getMessage());
        p.setStatus(PracticeEnum.PracticeStatusEnum.starting.getValue());
        p.setFinishTime(new Date(new Date().getTime() - 10000L));
        submit = practiceExerciseService.submit(practiceId, pqes, studentId);
        Assertions.assertEquals("练习已结束！", submit.getMessage());
        p.setFinishTime(new Date(new Date().getTime() + 100000L));
        p.setStatus(PracticeEnum.PracticeStatusEnum.end.getValue());
        submit = practiceExerciseService.submit(practiceId, pqes, studentId);
        Assertions.assertEquals("练习已结束！", submit.getMessage());
    }

}
