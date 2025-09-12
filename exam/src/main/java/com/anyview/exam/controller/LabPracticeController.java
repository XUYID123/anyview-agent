package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.QuestionRedisConstants;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.LabPracticeContent;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.exam.util.Base64Util;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.exam.util.RedisUtil;
import io.lettuce.core.RedisException;
import org.apache.commons.collections4.IterableUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-05-09 18:06
 **/
@RestController
@RequestMapping("/lab/practice")
public class LabPracticeController {

    private final PracticeExerciseService practiceExerciseService;

    public LabPracticeController(@Autowired PracticeExerciseService pes) {
        this.practiceExerciseService = pes;
    }

    /**
     * 学生提交该实验题一道练习题的答案
     * 本接口的前提是保证每一道实验题的练习题都有唯一指定的一个练习题id
     * <p>e.g.
     * 每一道被选中的题目，都有唯一的id
     * </p>
     * @param pqe practiceQuestionExerciseDto to accept request parameter,
     *            contained practice question id and answer
     * @return the result contained code and msg
     */
    @PostMapping("/submit")
    public ResultDto<?> submit(@RequestBody PracticeQuestionExercise pqe) {
        return ResultDto.buildSuccessMessage("ceshi");
        //pqe.setExerciseContent(Base64Util.decode(pqe.getExerciseContent()));
        //UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        //return practiceExerciseService.submitForLab(user, pqe);
    }

    /**
     * get submitted answers for a lab question(for student).
     * @param leId the student's exercise id for a lab question.
     * @return some practice exercises submitted, may be null
     */
    @GetMapping("/get/exercise/{labExerciseId}")
    public ResultDto<?> getPracticeExercisesForOneLab(@PathVariable("labExerciseId") Long leId) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        return practiceExerciseService.getLabPracticeExercises(user, leId);
    }

    @GetMapping("/get/exercise/one/{questionId}")
    public ResultDto<?> getForOne(@PathVariable("questionId") Long questionId) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        return practiceExerciseService.getLabPracticeExercisesForOne(user, questionId);
    }

    /**
     * get questions for a lab question(for student & teacher).
     * @param lqId the id for a lab question.
     * @return some questions for this lab
     */
    @GetMapping("/get/question/{schemeId}/{labQuestionId}")
    public ResultDto<?> getPracticeQuestionsForOneLab(@PathVariable("labQuestionId") Long lqId, @PathVariable("schemeId") Long schemeId) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        try {
            List<LabPracticeContent> resultDto = (List<LabPracticeContent>) RedisUtil.hget(QuestionRedisConstants.REDIS_LAB_PRACTICE_QUESTION_CACHE,  lqId + "_" + schemeId);
            if (!IterableUtils.isEmpty(resultDto)) {
                RedisUtil.hset(
                        QuestionRedisConstants.REDIS_LAB_PRACTICE_QUESTION_CACHE,
                        lqId + "_" + schemeId,
                        resultDto,
                        RedisConstants.COMMON_CACHE_TIME);
                return ResultDto.buildSuccessData(resultDto);
            }
        } catch (RedisException e) {
            e.printStackTrace();
        }
        ResultDto<List<LabPracticeContent>> results = practiceExerciseService.getLabPracticeQuestions(user, lqId, schemeId);
        try {
            if (results.isSuccessResult()) {
                RedisUtil.hset(
                        QuestionRedisConstants.REDIS_LAB_PRACTICE_QUESTION_CACHE,
                        lqId + "_" + schemeId,
                        results.getData(), RedisConstants.COMMON_CACHE_TIME);
            }
        } catch (RedisException e) {
            e.printStackTrace();
        }
        return results;
    }

    /**
     * get submitted answers with solutions for a lab exercise(for teacher).
     * @param  studentId 想获取对应学生id的数据.
     * @param  exerciseId the id for a lab exercise.
     * @return some practice exercises submitted, may be null
     */
    @GetMapping("/get/exercise/tea/{studentId}/{exerciseId}")
    public ResultDto<?> getPracticeExercisesByStudentIdForOneLab(@PathVariable("studentId") Long studentId,
                                                                 @PathVariable("exerciseId") Long exerciseId) {
        UserInfo user = new UserInfo();
        user.setId(studentId);
        user.setRoleId(EnumConstants.authorityEnum.student.getValue());
        return practiceExerciseService.getLabPracticeExercises(user, exerciseId);
    }

    /**
     * 获取一个学生的批改数据 for teacher
     * @param sId   studentId
     * @param leId  the student's exercise id for a lab question.
     * @return the student's correct exercise data list for one lab
     */
    @GetMapping("/get/correct")
    public ResultDto<?> getStudentPracticeCorrectListForOneLab(@RequestParam(value = "studentId") Long sId,
                                               @RequestParam(value = "labExerciseId") Long leId) {

        return null;
    }

}
