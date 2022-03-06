package com.anyview.exam.service.Impl;

import com.anyview.constants.PracticeEnum;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exam.service.ClassService;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.exam.service.PracticeQuestionService;
import com.anyview.exam.service.PracticeService;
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
    private PracticeService practiceService;

    @Resource
    private ClassService classService;

    @Resource
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;

    @Resource
    private StudentDao studentDao;

    @Resource
    private PracticeExerciseScoreDao practiceExerciseScoreDao;

    @Resource
    private PracticeQuestionService practiceQuestionService;

    @Resource
    private PracticeContentDao practiceContentDao;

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

    /**
     * 封装分页查询结果列表
     * @param pageable 分页数据
     * @return 分页查询结果
     */
    @Override
    public PageInfo<?> findStudentPracticeList(AnyviewPageable pageable){
        PageInfo<Practice> pageInfo = findByPage(pageable);
        List<StudentPracticeListDto> practiceListDtoList = new ArrayList<>(pageInfo.getList().size());
        Long id = ExamApplicationHelper.getCurrentUserInfo().getId();
        for (Practice practice : pageInfo.getList()) {
            StudentPracticeListDto practiceListDto = new StudentPracticeListDto();
            // set practice
            practiceListDto.setPractice(practice);
            // 学生题目总分
            practiceListDto.setPointSum(0);
            List<PracticeContent> practiceContents = practiceContentDao.selectByPracticeId(practice.getId());
            // 获取练习总分
            practiceContents.forEach(e -> practiceListDto.setPointSum(e.getPoint() + practiceListDto.getPointSum()));
            // 获取学生总分
            PracticeExerciseScore score = practiceExerciseScoreDao.findByPracticeIdAndStudentId(practice.getId(), id);
            Integer stuScore = score != null ? score.getScore() : 0;
            practiceListDto.setStudentPoint(stuScore);
            practiceListDto.setIsSubmit(score != null ? score.getIsSubmit() : 0);
            practiceListDtoList.add(practiceListDto);
        }
        return new AnyviewPageInfo<>(practiceListDtoList);
    }

    /**
     * 提交练习 提交的时候直接覆盖上一次的提交
     * @param practiceId 练习id
     * @param practiceQuestionExercises 学生答案
     * @param studentId 学生id
     */
    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> submit(Long practiceId, List<PracticeQuestionExercise> practiceQuestionExercises, Long studentId) {
        log.info("学生:'{}'提交练习答案:'{}'", studentId, practiceId);
        Date currentTime = new Date();
        Map<String, Object> map = new HashMap<>(1);
        // TODO: 这里应该限制学生提交能搜索的练习范围
        map.put("id", practiceId);
        List<Practice> practices = practiceService.findByParams(map);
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
            practiceService.incrSubmitNumber(practiceId);
            // 自增提交次数以及修改最后提交时间
            exerciseScore.setSubmitTime(new Date());
            exerciseScore.setUpdatedDate(new Date());
            practiceExerciseScoreDao.increSubmitNumber(exerciseScore);
        }
        // 设置
        practiceQuestionExercises.forEach(e -> {
            e.setStudentId(studentId);
            e.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
            e.setScore(0);
            e.setSubmitTime(currentTime);
        });
        return practiceExerciseDao.insertExercise(practiceQuestionExercises) > 0
                ? ResultDto.buildSuccessMessage("提交成功！") : ResultDto.buildSimpleErrorMessage("提交失败，请联系教师或管理员！");
    }

    @Override
    public List<PracticeQuestionExercise> getList(Long practiceId, Long studentId) {
        return practiceExerciseDao.selectList(practiceId, studentId);
    }

    /**
     * 自动批改练习（选择题）
     * @param practiceId 练习id
     */
    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public boolean autoEvaluatePractice(Long practiceId) {
        // TODO: 使用线程池优化？？
        ObjectMapper objectMapper = new ObjectMapper();
        // 存储正确答案
        Map<Long, List<Boolean>> solutionsMap = new HashMap<>(5);
        // 获取练习
        Practice practice = practiceService.getPracticeWithoutCheck(practiceId);
        if(practice == null || !PracticeEnum.PracticeStatusEnum.end.getValue().equals(practice.getStatus())){
            return false;
        }
        // 获取练习的问题
        List<PracticeQuestionListDto> questionList = practiceQuestionService.getById(practiceId);
        // 获取正确答案
        questionList.forEach(e -> {
            PracticeQuestion practiceQuestion = e.getPracticeQuestion();
            // 过滤掉选择题以外的题目
            if(SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue() != practiceQuestion.getType()){
                Map<String, Object> params = Collections.singletonMap("practiceQuestionId", practiceQuestion.getId());
                List<PracticeQuestionSolution> practiceQuestionSolutions =  practiceQuestionSolutionDao.findByParams(params);
                if (practiceQuestionSolutions != null && practiceQuestionSolutions.size() > 0) {
                    PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
                    if (practiceQuestionSolution.getOptionSolutionJson() != null) {
                        try {
                            solutionsMap.put(practiceQuestion.getId(),objectMapper.readValue(practiceQuestionSolution.getOptionSolutionJson(), List.class));
                        } catch (JsonProcessingException ex) {
                            log.warn(">> json格式转换obj失败！ > practiceQuestionId:{} > optionSolutionJson:{}"
                                    , practiceQuestion.getId()
                                    , practiceQuestionSolution.getOptionSolutionJson());
                        }
                    }
                }
            }
        });
        // 是选择题的练习题id
        Set<Long> keySet = solutionsMap.keySet();
        // 获取参与练习的班级id集合
        List<ClassSelectDto> classes = classService.getByPracticeId(practice.getId());
        for (ClassSelectDto aClass : classes) {
            // 获取所有学生id
            List<Long> studentIds = studentDao.selectAllStudentIdByClassId(aClass.getClassId());
            studentIds.forEach(id -> {
                List<PracticeQuestionExercise> exercises = getList(practiceId, id);
                PracticeExerciseScore exerciseScore = practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, id);
                // TODO: 防止缺考者
                if(exercises != null && exercises.size() > 0){
                    exercises.forEach(exercise -> {
                        // 遍历检查答案的循环变量
                        int i = 0;
                        // 如果是选择题, 遍历查看是否正确并给分
                        if(exercise != null && keySet.contains(exercise.getPracticeContent().getPracticeQuestionId())){
                            // 学生答案的json形式
                            String exerciseContent = exercise.getExerciseContent();
                            List<Boolean> studentSolutions = null;
                            try {
                                // 将json string转为object
                                studentSolutions = objectMapper.readValue(exerciseContent, List.class);
                            } catch (JsonProcessingException ex) {
                                log.warn(">> json格式转换obj失败！ > exerciseId:{} > optionSolutionJson:{}"
                                        , exercise.getId()
                                        , exerciseContent);
                            }
                            List<Boolean> solutions = solutionsMap.get(exercise.getPracticeContent().getPracticeQuestionId());
                            if(studentSolutions != null){
                                for (i = 0; i < solutions.size(); i++) {
                                    if(!solutions.get(i).equals(studentSolutions.get(i))){
                                        break;
                                    }
                                }
                            }
                            // 全对给满分, 少选漏选错选通通0分
                            if(i == solutions.size()){
                                exercise.setScore(exercise.getPracticeContent().getPoint());
                                exerciseScore.setScore(exerciseScore.getScore() + exercise.getScore());
                            }
                            // 一律设置为批改过
                            exercise.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.correct.getValue());
                            exercise.setCorrectTime(new Date());
                            practiceExerciseDao.updateEvaluateResult(exercise);
                        }
                    });
                }
                // 修改总分数表
                exerciseScore.setUpdatedDate(new Date());
                practiceExerciseScoreDao.updateScore(exerciseScore);
            });
        }
        return true;
    }

    /**
     * 获取自己的分数表
     * @param practiceId 练习id
     * @return 分数表
     */
    @Override
    public ResultDto<PracticeExerciseScore> getScoreInfo(Long practiceId) {
        return ResultDto.buildSuccessData(practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, ExamApplicationHelper.getCurrentUserInfo().getId()));
    }

}
