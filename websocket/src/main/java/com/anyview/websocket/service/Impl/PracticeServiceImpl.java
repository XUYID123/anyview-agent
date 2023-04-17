package com.anyview.websocket.service.Impl;

import com.anyview.constants.*;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.websocket.service.ClassService;
import com.anyview.websocket.service.PracticeQuestionService;
import com.anyview.websocket.service.PracticeService;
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
 * @author zxd
 * @date 2021-11-13 16:35
 **/
@Service
@Slf4j
public class PracticeServiceImpl extends BaseServiceImpl<Long, Practice> implements PracticeService {

    @Resource
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;


    @Resource
    private PracticeDao practiceDao;

    @Resource
    private PracticeContentDao practiceContentDao;

    @Resource
    private PracticeExerciseDao practiceExerciseDao;

    @Resource
    private ClassService classService;

    @Resource
    private StudentDao studentDao;

    @Resource
    private PracticeExerciseScoreDao practiceExerciseScoreDao;

    @Resource
    private PracticeQuestionService practiceQuestionService;


    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceDao;
    }

    /**
     * 分页查找练习列表
     *
     * @param pageable 分页的东西,包装成一个对象
     * @return 分页的练习列表
     */
    @Override
    public PageInfo<Practice> findByPage(AnyviewPageable pageable) {
        PageInfo<Practice> practicePageInfo = super.findByPage(pageable);
        practicePageInfo.getList().forEach(e -> {
            e.setClassEntities(classService.getByPracticeId(e.getId()));
        });
        return practicePageInfo;
    }


    @Override
    public List<Practice> findByParams(Map<String, ?> params) {
        List<Practice> practices = practiceDao.findByParams(params);
        if (practices.size() == 0) {
            return practices;
        }
        practices.forEach(e -> {
            e.setClassEntities(classService.getByPracticeId(e.getId()));
        });
        return practices;
    }


    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public void changeStatusToFinish(Long practiceId) {
        Practice practice = find(practiceId);
        if (practice != null && !PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(practice.getStatus())) {
            // change practice status
            practice.setStatus(PracticeEnum.PracticeStatusEnum.end.getValue());
            practice.setUpdatedDate(new Date());
            practice.setCanModify(0);
            update(practice);
            log.info("练习:'{}'已结束, 最后操作人:'{}'", practice.getId(), practice.getIdOfUpdatedBy());
        }
    }


    private List<PracticeQuestionExercise> getPracticeQuestionExerciseList(Long pId, Long sId) {
        List<PracticeQuestionExercise> practiceQuestionExercises = practiceExerciseDao.selectList(pId, sId);
        for (PracticeQuestionExercise pqe : practiceQuestionExercises) {
            if (pqe != null) {
                if (pqe.getPracticeQuestionId() == null && pqe.getPracticeContentId() != null) {
                    pqe.setPracticeContent(practiceContentDao.findByPracticeContentId(pqe.getPracticeContentId()));
                } else {
                    pqe.setPracticeContent(practiceContentDao.findByPracticeIdAndPracticeQuestionId(pId, pqe.getPracticeQuestionId()));
                }
            }
        }
        return practiceQuestionExercises;
    }

    @Override
    public Practice getPracticeWithoutCheck(Long practiceId) {
        Map<String, Object> map = new HashMap<>(1);
        map.put("id", practiceId);
        List<Practice> practices = this.findByParams(map);
        if (practices == null || practices.size() == 0) {
            return null;
        }
        return practices.get(0);
    }

    @Override
    public Practice find(Long aLong) {
        Practice practice = super.find(aLong);
        practice.setClassEntities(classService.getByPracticeId(practice.getId()));
        return practice;
    }





    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public boolean autoEvaluatePractice(Long practiceId) {
        ObjectMapper objectMapper = new ObjectMapper();
        // 存储正确答案
        Map<Long, List<Boolean>> solutionsMap = new HashMap<>(5);
        // 获取练习
        Practice practice = getPracticeWithoutCheck(practiceId);
        if (practice == null || !PracticeEnum.PracticeStatusEnum.end.getValue().equals(practice.getStatus())) {
            return false;
        }
        // 获取练习的问题
        List<PracticeQuestionListDto> questionList = practiceQuestionService.getById(practiceId, true).getPracticeQuestionList();
        // 获取正确答案
        questionList.forEach(e -> {
            PracticeQuestion practiceQuestion = e.getPracticeQuestion();
            // 过滤掉选择题以外的题目
            if (!QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue().equals(practiceQuestion.getType())) {
                Map<String, Object> params = Collections.singletonMap("practiceQuestionId", practiceQuestion.getId());
                List<PracticeQuestionSolution> practiceQuestionSolutions = practiceQuestionSolutionDao.findByParams(params);
                if (practiceQuestionSolutions != null && practiceQuestionSolutions.size() > 0) {
                    PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
                    if (practiceQuestionSolution.getOptionSolutionJson() != null) {
                        try {
                            solutionsMap.put(practiceQuestion.getId(), objectMapper.readValue(practiceQuestionSolution.getOptionSolutionJson(), List.class));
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
                List<PracticeQuestionExercise> exercises = getPracticeQuestionExerciseList(practiceId, id);
                PracticeExerciseScore exerciseScore = findInitByPracticeIdAndStudentId(practiceId, id);
                // TODO: 防止缺考者
                if (exercises != null && exercises.size() > 0) {
                    exercises.forEach(exercise -> {
                        // 遍历检查答案的循环变量
                        int i = 0;
                        // 如果是选择题, 遍历查看是否正确并给分
                        if (exercise != null && keySet.contains(exercise.getPracticeContent().getPracticeQuestionId())) {
                            // 学生答案的json形式
                            String exerciseContent = exercise.getExerciseContent();
                            List<Boolean> studentSolutions = null;
                            try {
                                if (exerciseContent != null && !"".equals(exerciseContent)) {
                                    // 将json string转为object
                                    studentSolutions = objectMapper.readValue(exerciseContent, List.class);
                                }
                            } catch (JsonProcessingException ex) {
                                log.warn(">> json格式转换obj失败！ > exerciseId:{} > optionSolutionJson:{}"
                                        , exercise.getId()
                                        , exerciseContent);
                            }
                            List<Boolean> solutions = solutionsMap.get(exercise.getPracticeContent().getPracticeQuestionId());
                            if (studentSolutions != null) {
                                for (i = 0; i < solutions.size() && i < studentSolutions.size(); i++) {
                                    if (!solutions.get(i).equals(studentSolutions.get(i))) {
                                        break;
                                    }
                                }
                            }
                            // 已批改的重新批改
                            if (PracticeEnum.ExerciseCorrectEnum.correct.getValue().equals(exercise.getIsCorrect())) {
                                exerciseScore.setScore(exerciseScore.getScore() - exercise.getScore());
                            }
                            // 全对给满分, 少选漏选错选通通0分
                            if (i == solutions.size()) {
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

    private PracticeExerciseScore findInitByPracticeIdAndStudentId(Long practiceId, Long id) {
        PracticeExerciseScore exerciseScore = practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, id);
        // 后加入班级的人，没有经过publish阶段，因此没有初始化exerciseScore。这里补充
        if (exerciseScore == null) {
            exerciseScore = new PracticeExerciseScore(id, practiceId, 0, 0, 0);
            exerciseScore.setIsSubmit(PracticeEnum.ExerciseSubmitEnum.notSubmit.getValue());
            exerciseScore.setCreatedDate(new Date());
            exerciseScore.setUpdatedDate(new Date());
            exerciseScore.setIdOfCreatedBy(id);
            exerciseScore.setIdOfUpdatedBy(id);
            exerciseScore.setRoleIdOfCreatedBy(EnumConstants.authorityEnum.student.getValue());
            exerciseScore.setRoleIdOfUpdatedBy(EnumConstants.authorityEnum.student.getValue());
            exerciseScore.setEnabled(true);
            List<PracticeExerciseScore> res = new ArrayList<>(1);
            res.add(exerciseScore);
            practiceExerciseScoreDao.insertBatchExerciseScore(res);
        }
        return exerciseScore;
    }


}