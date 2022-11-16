package com.anyview.exam.service;

import com.anyview.constants.QuestionEnum;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.exam.service.Impl.PracticeExerciseServiceImpl;
import com.anyview.constants.PracticeEnum;
import com.anyview.dto.ClassSelectDto;
import com.anyview.dto.PracticeQuestionInfo;
import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.exam.service.Impl.PracticeQuestionServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.jupiter.api.Assertions;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.util.*;

/**
 * @author Makonike
 * @date 2022-07-10 22:30
 **/
@Slf4j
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
    PracticeContentDao practiceContentDao;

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

    @Mock
    private LabSchemePracticeQuestionFinishTimeDao labSchemePracticeQuestionFinishTimeDao;

    @Mock
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;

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
        pqe.setIsTempSaved(false);
        pqe.setExerciseContent("test,test");
        Long leId = 1L;
        Long lqId = 1L;
        LabPracticeContent lpc = new LabPracticeContent();
        LabScore ls = new LabScore();
        ls.setId(1L);
        ls.setScore(1);
        ls.setPracticeScore(1);
        LabExercise le = new LabExercise();
        Long schemeId = 1L;
        le.setSchemeId(schemeId);
        Map<String, Object> params = Collections.singletonMap("practiceQuestionId", pqe.getPracticeQuestionId());
        List<PracticeQuestionSolution> practiceQuestionSolutions = new ArrayList<>();

        Mockito.when(labExerciseDao.findIdByPracticeQuestionAndStudentId(pqe.getPracticeQuestionId(), user.getId())).thenReturn(leId);
        Mockito.when(practiceQuestionDao.findType(pqe.getPracticeQuestionId())).thenReturn(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue());
        Mockito.when(practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), pqe.getPracticeQuestionId())).thenReturn(null);
        Mockito.when(practiceExerciseDao.insertExercise(pqe)).thenReturn(1L);
        Mockito.when(labExerciseDao.findQuestionIdByLabExerciseId(leId)).thenReturn(lqId);
        Mockito.when(labPracticeContentDao.findByPracticeQuestionIdAndLabQuestionId(pqe.getPracticeQuestionId(), lqId)).thenReturn(lpc);
        Mockito.when(labScoreDao.findByLabExerciseIdAndStudentId(leId, user.getId())).thenReturn(ls);
        Mockito.when(labExerciseDao.findByPracticeQuestionAndStudentId(pqe.getPracticeQuestionId(), user.getId())).thenReturn(le);
        Mockito.when(labSchemePracticeQuestionFinishTimeDao.findBySchemeIdAndPracticeQuestionId(le.getSchemeId(), pqe.getPracticeQuestionId())).thenReturn(null);
        Mockito.when(practiceQuestionSolutionDao.findByParams(params)).thenReturn(practiceQuestionSolutions);

        ResultDto<?> resultDto = practiceExerciseService.submitForLab(user, pqe);
        Assertions.assertEquals(200, resultDto.getCode());

        pqe.setExerciseContent("[false,false,false,false]");
        Mockito.when(practiceQuestionDao.findType(pqe.getPracticeQuestionId())).thenReturn(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue());
        ResultDto<?> resultDto1 = practiceExerciseService.submitForLab(user, pqe);
        Assertions.assertEquals(1, resultDto1.getCode());
        Assertions.assertEquals("请确保至少输入了一个非空格字符 or 上传了一张图片 or 上传了一个视频 or 上传了一个附件", resultDto1.getMessage());

        pqe.setExerciseContent("[false,false,true,false]");
        ResultDto<?> resultDto2 = practiceExerciseService.submitForLab(user, pqe);
        Assertions.assertEquals(200, resultDto2.getCode());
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
        Mockito.when(practiceQuestionDao.findType(pqId)).thenReturn(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue());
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
        Mockito.when(practiceQuestionDao.findType(pqId2)).thenReturn(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue());
        Mockito.when(practiceExerciseDao.insertExercise(exercise)).thenReturn(1L);
        labPracticeExercisesForOne = practiceExerciseService.getLabPracticeExercisesForOne(user, pqId2);
        Assertions.assertNull(labPracticeExercisesForOne.getData());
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
        List<OptionSelect> optionSelects = new ArrayList<>(4);
        OptionSelect os1 = new OptionSelect();
        os1.setContent("true");
        OptionSelect os2 = new OptionSelect();
        os1.setContent("false");
        OptionSelect os3 = new OptionSelect();
        os1.setContent("false");
        OptionSelect os4 = new OptionSelect();
        os1.setContent("false");
        optionSelects.add(os1);
        optionSelects.add(os2);
        optionSelects.add(os3);
        optionSelects.add(os4);
        pq.setOptionSelects(optionSelects);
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
        Mockito.when(practiceContentDao.findByPracticeContentId(pqe1.getPracticeContentId())).thenReturn(pc);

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
