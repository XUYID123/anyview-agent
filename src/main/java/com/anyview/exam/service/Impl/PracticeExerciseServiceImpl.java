package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.PracticeEnum;
import com.anyview.constants.QuestionEnum;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exam.constants.PracticeConstants;
import com.anyview.exam.service.ClassService;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.exam.service.PracticeQuestionService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 练习-service
 * 主要用来写学生端的操作
 * @author Makonike
 * @date 2021-11-21 11:19
 **/
@Service
@Slf4j
public class PracticeExerciseServiceImpl extends BaseServiceImpl<Long, Practice> implements PracticeExerciseService {

    @Resource
    private PracticeExerciseDao practiceExerciseDao;

    @Resource
    private ClassService classService;

    @Resource
    private PracticeDao practiceDao;

    @Resource
    private PracticeQuestionService practiceQuestionService;

    @Resource
    private PracticeExerciseScoreDao practiceExerciseScoreDao;

    @Resource
    private PracticeContentDao practiceContentDao;

    @Resource
    private LabScoreDao labScoreDao;

    @Resource
    private LabExerciseDao labExerciseDao;

    @Resource
    private PracticeQuestionDao practiceQuestionDao;

    @Resource
    private LabPracticeContentDao labPracticeContentDao;

    @Resource
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;

    @Resource
    private OptionSelectDao optionSelectDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceExerciseDao;
    }

    /**
     * 学生查找自己的所有练习，可筛选课程和各种字段排序
     *  <br/> ==========关于参数 <br/>
     * studentId 学生id 必选  <br/>
     * courseArrangeId 课程编排id 可选  <br/>
     * @param pageable 分页数据  <br/>
     * ==========以下为可排序字段 <br/>
     * name 练习名  <br/>
     * questionNumber 所含问题  <br/>
     * submitNumber 提交人数  <br/>
     * beginTime 开始时间  <br/>
     * finishTime 截至时间  <br/>
     * status 状态 0-进行中 1-未进行 2-已结束  <br/>
     * @return 学生自己的所有练习
     */
    @Override
    public PageInfo<Practice> findByPage(AnyviewPageable pageable) {
        return super.findByPage(pageable);
    }

    @Override
    public PageInfo<?> findStudentPracticeList(AnyviewPageable pageable){
        PageInfo<Practice> pageInfo = findByPage(pageable);
        List<StudentPracticeListDto> practiceListDtoList = new ArrayList<>(pageInfo.getList().size());
        Long id = ExamApplicationHelper.getCurrentUserInfo().getId();
        for (Practice practice : pageInfo.getList()) {
            AtomicInteger completeNum = new AtomicInteger();
            StudentPracticeListDto practiceListDto = new StudentPracticeListDto();
            // set practice
            practiceListDto.setPractice(practice);
            // 学生题目总分
            practiceListDto.setPointSum(0);
            List<PracticeContent> practiceContents = practiceContentDao.selectByPracticeId(practice.getId());
            // 获取练习总分
            practiceContents.forEach(e -> {
                practiceListDto.setPointSum(e.getPoint() + practiceListDto.getPointSum());
                PracticeQuestionExercise pqe = practiceExerciseDao.findByStudentIdAndPracticeContentId(id, e.getId());
                if (pqe != null && pqe.getExerciseContent() != null) {
                    if (!PracticeConstants.EMPTY_EXERCISE_CONTENT.equals(pqe.getExerciseContent()) && !PracticeConstants.EMPTY_OPTION_CONTENT.equals(pqe.getExerciseContent())) {
                        completeNum.getAndIncrement();
                    }
                }
            });
            // 获取学生总分
            PracticeExerciseScore score = practiceExerciseScoreDao.findByPracticeIdAndStudentId(practice.getId(), id);
            Integer stuScore = score != null ? score.getScore() : 0;
            practiceListDto.setStudentPoint(stuScore);
            practiceListDto.setIsSubmit(score != null ? score.getIsSubmit() : 0);
            practiceListDto.setCompleteNum(completeNum.get());
            practiceListDtoList.add(practiceListDto);
        }
        return new AnyviewPageInfo<>(practiceListDtoList);
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> submit(Long practiceId, List<PracticeQuestionExercise> practiceQuestionExercises, Long studentId) {
        log.info("学生:'{}'提交练习答案:'{}'", studentId, practiceId);
        Date currentTime = new Date();
        Map<String, Object> map = new HashMap<>(1);
        // TODO: 这里应该限制学生提交能搜索的练习范围
        map.put("id", practiceId);
        List<Practice> practices = findPracticeListByParams(map);
        if(practices.size() == 0){
            return ResultDto.buildSimpleErrorMessage("找不到该练习！");
        }
        Practice practice = practices.get(0);
        // 未开始
        if(PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(practice.getStatus())){
            return ResultDto.buildSimpleErrorMessage("练习未开始!");
        }
        // 已结束
        if(practice.getFinishTime().before(currentTime) || PracticeEnum.PracticeStatusEnum.end.getValue().equals(practice.getStatus())){
            return ResultDto.buildSimpleErrorMessage("练习已结束!");
        }

        PracticeExerciseScore exerciseScore = practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, studentId);
        // 删除上一次的学生答案, 如果是第一次提交就自增提交人数
        if(practiceExerciseDao.deleteAllExercise(practiceId, studentId) <= 0){
            practiceDao.increSubmitNumber(practiceId);
            // 自增提交次数以及修改最后提交时间
            exerciseScore.setSubmitTime(new Date());
            exerciseScore.setUpdatedDate(new Date());
            practiceExerciseScoreDao.increSubmitNumber(exerciseScore);
        }
        // 设置
        practiceQuestionExercises.forEach(e -> {
            e.setPracticeQuestionId(practiceContentDao.findIdByPracticeQuestionContentId(e.getPracticeContentId()));
            e.setStudentId(studentId);
            e.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
            e.setScore(0);
            e.setSubmitTime(currentTime);
        });
        return practiceExerciseDao.insertExercises(practiceQuestionExercises) > 0
                ? ResultDto.buildSuccessMessage("提交成功！") : ResultDto.buildSimpleErrorMessage("提交失败，请联系教师或管理员！");
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, Error.class})
    public ResultDto<?> submitForLab(UserInfo user, PracticeQuestionExercise pqe) {
        log.info("学生:'{}'提交实验练习题答案:'{}'", user.getId(), pqe.getPracticeQuestionId());
        boolean isSelect = false;
        boolean isSubmit = false;
        int score = 0;
        Date currentTime = new Date();
        // 获取练习答案
        Long leId = labExerciseDao.findIdByPracticeQuestionAndStudentId(pqe.getPracticeQuestionId(), user.getId());
        // 获取相关练习题题目信息
        Integer type = practiceQuestionDao.findType(pqe.getPracticeQuestionId());
        // TODO: 此处应该限制学生能提交的练习的范围
        if (type == null) {
            return ResultDto.buildSimpleErrorMessage("提交失败，请联系教师或管理员！");
        }
        PracticeQuestionExercise old = practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), pqe.getPracticeQuestionId());

        // 冗余的懒加载，用于防止一些特殊情况
        // 比如新添加进班级的学生没有初始化该练习...
        if (old == null) {
            old = initLabPracticeExercise(pqe.getPracticeQuestionId(), user);
        }
        if (old.getSubmitTime() != null) {
            isSubmit = true;
        }
        // 如果是简答题，直接覆盖就可以了
        // 如果是选择题则只允许提交一次，且提交后自动判分
        if (!Integer.valueOf(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue()).equals(type)) {
            // 查看是否已存在，存在提交记录就直接返回
            if (isSubmit) {
                return ResultDto.buildSimpleErrorMessage("您已提交过本题答案，不可重复提交！");
            }
            isSelect = true;
        }
        if (isSelect) {
            // 自动判分
            score = autoEvaluate(pqe);
        }

        // get lab score
        LabScore labScore = labScoreDao.findByLabExerciseIdAndStudentId(leId, user.getId());

        if(!isSubmit){
            // 自增提交次数以及修改最后提交时间
            if (labScore != null) {
                labScore.setSubmitTime(new Date());
                labScore.setUpdateTime(new Date());
                labScore.setUpdatePersonId(user.getId());
                // TODO: 为什么权限id用Long？
                labScore.setUpdatePersonRoleId(user.getRoleId().intValue());
                labScore.setScore(labScore.getScore() + score);
                labScore.setPracticeScore(labScore.getPracticeScore() + score);
                labScoreDao.increSubmitNumber(labScore.getId());
            }
        }
        pqe.setId(old.getId());
        pqe.setStudentId(user.getId());
        pqe.setIsCorrect(isSelect ? PracticeEnum.ExerciseCorrectEnum.correct.getValue() : PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
        pqe.setScore(score);
        pqe.setSubmitTime(currentTime);
        practiceExerciseDao.updatePracticeExercise(pqe);
        return ResultDto.buildSuccessMessage("提交成功！");
    }

    @Override
    public ResultDto<?> getLabPracticeExercises(UserInfo user, Long labExerciseId) {
        Long qId = labExerciseDao.findQuestionIdByLabExerciseId(labExerciseId);
        UserInfo trueUser = ExamApplicationHelper.getCurrentUserInfo();
        boolean isTeacher = !EnumConstants.authorityEnum.student.getValue().equals(trueUser.getRoleId());
        List<LabPracticeContent> contents = labPracticeContentDao.findByLabQuestionId(qId);
        contents.forEach(e -> {
            PracticeQuestionListDto pql = new PracticeQuestionListDto();
            PracticeQuestionExercise pqe = practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), e.getPracticeQuestionId());
            // 冗余的懒加载，一般情况下已经初始化完成了
            // 为了防止某些特殊情况
            if (pqe == null) {
                pqe = initLabPracticeExercise(e.getPracticeQuestionId(), user);
            }
            e.setPqe(pqe);
            // 如果是已批改的，顺便将正确答案也一并返回
            if (isTeacher || PracticeEnum.ExerciseCorrectEnum.correct.getValue().equals(pqe.getIsCorrect())) {
                // 获取正确答案
                practiceQuestionService.addSolution(pql, e.getPracticeQuestionId());
            } else {
                // todo: 与前端商量
            }
            e.setPqd(pql);
        });
        return ResultDto.buildSuccessData(contents);
    }

    /**
     * 初始化实验练习题
     * @param pqId 练习题id
     * @param user 学生
     * @return 练习题答案
     */
    private PracticeQuestionExercise initLabPracticeExercise(Long pqId, UserInfo user) {
        PracticeQuestionExercise pqe = new PracticeQuestionExercise();
        Integer type = practiceQuestionDao.findType(pqId);
        if (Integer.valueOf(SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue()).equals(type)) {
            // 填空题初始化
            pqe.setExerciseContent(PracticeConstants.EMPTY_EXERCISE_CONTENT);
        } else {
            pqe.setExerciseContent(PracticeConstants.EMPTY_OPTION_CONTENT);
        }
        pqe.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
        pqe.setSubmitTime(null);
        pqe.setScore(0);
        pqe.setStudentId(user.getId());
        practiceExerciseDao.insertExercise(pqe);
        return pqe;
    }

    @Override
    public ResultDto<?> getLabPracticeQuestions(UserInfo user, Long labQuestionId) {
        List<LabPracticeContent> contents = labPracticeContentDao.findByLabQuestionId(labQuestionId);
        ObjectMapper objectMapper = new ObjectMapper();
        contents.forEach(e -> {
            PracticeQuestion pq = practiceQuestionDao.find(e.getPracticeQuestionId());
            // done: 为选择题添加选项
            if (pq != null && !Integer.valueOf(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue()).equals(pq.getType())) {
                List<OptionSelect> os = optionSelectDao.findListByLabPracticeQuestionId(pq.getId());
                os.forEach(a -> {
                    try {
                        a.setContent(objectMapper.readValue(a.getContentJson(), List.class));
                        a.setIndex(objectMapper.readValue(a.getIndexJson(), List.class));
                        a.setIndexJson(null);
                        a.setContentJson(null);
                    } catch (JsonProcessingException ex) {
                        ex.printStackTrace();
                    }
                });
                pq.setOptionSelects(os);
            }
            e.setPq(pq);
        });
        return ResultDto.buildSuccessData(contents);
    }

    @Override
    public Integer autoEvaluate(PracticeQuestionExercise pqe) {
        int score = 0;
        ObjectMapper objectMapper = new ObjectMapper();
        // 存储正确答案
        List<Boolean> solutions = null;
        // 获取学生答案
        List<Boolean> studentSolutions = null;
        try {
            if (pqe.getExerciseContent() != null && !"".equals(pqe.getExerciseContent())){
                // 将json string转为object
                studentSolutions = objectMapper.readValue(pqe.getExerciseContent(), List.class);
            }
        } catch (JsonProcessingException ex) {
            log.warn(">> json格式转换obj失败！ > exerciseId:{} > optionSolutionJson:{}"
                    , pqe.getId()
                    , pqe.getExerciseContent());
        }
        // 获取答案
        Map<String, Object> params = Collections.singletonMap("practiceQuestionId", pqe.getPracticeQuestionId());
        List<PracticeQuestionSolution> practiceQuestionSolutions =  practiceQuestionSolutionDao.findByParams(params);
        if (practiceQuestionSolutions != null && practiceQuestionSolutions.size() > 0) {
            PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
            if (practiceQuestionSolution.getOptionSolutionJson() != null) {
                try {
                    solutions = objectMapper.readValue(practiceQuestionSolution.getOptionSolutionJson(), List.class);
                } catch (JsonProcessingException ex) {
                    log.warn(">> json格式转换obj失败！ > practiceQuestionId:{} > optionSolutionJson:{}"
                            , pqe.getPracticeQuestionId()
                            , practiceQuestionSolution.getOptionSolutionJson());
                }
            }
        }
        // 遍历判分
        int i = 0;
        if(studentSolutions != null && solutions != null){
            for (i = 0; i < solutions.size(); i++) {
                if(!solutions.get(i).equals(studentSolutions.get(i))){
                    break;
                }
            }
        }
        // 全对给满分, 少选漏选错选通通0分
        if(solutions != null && i == solutions.size()){
            LabPracticeContent lpc = labPracticeContentDao.findByPracticeQuestionId(pqe.getPracticeQuestionId());
            if (lpc != null) {
                score = lpc.getPoint();
            }
        }
        return score;
    }

    @Override
    public List<PracticeQuestionExercise> getList(Long pId, Long sId) {
        List<PracticeQuestionExercise> practiceQuestionExercises = practiceExerciseDao.selectList(pId, sId);
        for (PracticeQuestionExercise pqe : practiceQuestionExercises) {
            if(pqe != null){
                pqe.setPracticeContent(practiceContentDao.findByPracticeIdAndPracticeQuestionId(pId, pqe.getPracticeQuestionId()));
            }
        }
        return practiceQuestionExercises;
    }

    private List<Practice> findPracticeListByParams(Map<String, Object> params){
        List<Practice> practices = practiceDao.findByParams(params);
        if(practices.size() == 0){
            return practices;
        }
        practices.forEach(e -> {
            e.setClassEntities(classService.getByPracticeId(e.getId()));
        });
        return practices;
    }

    @Override
    public ResultDto<PracticeExerciseScore> getScoreInfo(Long practiceId) {
        return ResultDto.buildSuccessData(practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, ExamApplicationHelper.getCurrentUserInfo().getId()));
    }

    @Override
    public ResultDto<?> getPracticeStatus(Long practiceId) {
        return ResultDto.buildSuccessData(practiceDao.findPracticeStatus(practiceId));
    }

}
