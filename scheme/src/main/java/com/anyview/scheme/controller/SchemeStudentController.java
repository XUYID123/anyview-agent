package com.anyview.scheme.controller;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.FileDto;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.scheme.service.ExerciseService;
import com.anyview.scheme.service.LabQuestionService;
import com.anyview.scheme.service.QuestionService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.scheme.util.Base64Util;
import com.anyview.scheme.util.SchemeApplicationHelper;
import org.dom4j.DocumentException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.anyview.constants.ResultCodeEnum.QuestionRes;

/**
 * 学生作业表的controller
 * @author fzw
 * @date 2022-05-16 10:48
 */
@RestController
@RequestMapping("/scheme")
public class SchemeStudentController {

    @Resource
    private ExerciseService exerciseService;

    @Resource
    private SchemeService schemeService;

    @Resource
    private QuestionService questionService;

    @Resource
    private LabQuestionService labQuestionService;

    /**
     * 学生端的作业表获取
     */
    @GetMapping("/list/student")
    public ResultDto<?> getSchemes() {
        // 获取当前用户信息
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();

        // 判断用户权限
        if (!userInfo.isStudent()) {
            throw new RuntimeException(userInfo + "不是学生");
        }

        return ResultDto.buildSuccessData(ResultCodeEnum.SchemeRes.getCode(), schemeService.listSchemesOfHomeWorkByStudentId(userInfo.getId()));
    }

    /**
     * 单个编程题答题具体信息获取，内容+学生答案
     * @param exerciseId 作业表id
     */
    @GetMapping("/list/student/{exerciseId}")
    public ResultDto<JSONObject> getExercise(@PathVariable("exerciseId") Long exerciseId) throws DocumentException {
        JSONObject jsonObject = schemeService.getCodeExercise(exerciseId);
        return ResultDto.buildSuccessData(QuestionRes.getCode(), jsonObject);
    }

    /**
     * 单个实验题答题具体信息获取，内容+学生答案
     * @param exerciseId exerciseId
     */
    @GetMapping("/list/student/lab/{exerciseId}")
    public ResultDto<JSONObject> getLabExercise(@PathVariable("exerciseId") Long exerciseId) throws DocumentException {
        JSONObject jsonObject = schemeService.getLabExercise(exerciseId);
        return ResultDto.buildSuccessData(QuestionRes.getCode(), jsonObject);
    }

    /**
     * 单个实验题答题具体信息获取，内容+学生答案
     * @param exerciseId exerciseId
     */
    @GetMapping("/list/student/courseDesign/{exerciseId}")
    public ResultDto<JSONObject> getCourseDesignExercise(@PathVariable("exerciseId") Long exerciseId) throws DocumentException {
        JSONObject jsonObject = schemeService.getCourseDesignExercise(exerciseId);
        return ResultDto.buildSuccessData(QuestionRes.getCode(), jsonObject);
    }

    /**
     * 获取某个作业表的具体信息
     */
    @GetMapping("/list/student/detail/{exerciseId}")
    public ResultDto<JSONObject> getAllInformationOfExercise(@PathVariable("exerciseId") Long exerciseId) {
        JSONObject jsonObject = new JSONObject();

        Map<String,Object> questionMap = new HashMap<>();
        Exercise exercise = exerciseService.find(exerciseId);

        // 如果没有删除
        if (exercise.getEnabled()) {
            Question question = questionService.find(exercise.getPid());

            //空则设成0
            if (exercise.getAccumTime() == null) {
                exercise.setAccumTime(0L);
            }
            question.setStuAnswer(question.getStuAnswer().replace("Allinclude.h", "allinclude.h"));
            questionMap.put("name",question.getName());
            questionMap.put("updateTime",question.getUpdatedDate());
            questionMap.put("remark",question.getRemark());
            questionMap.put("difficulty",question.getDifficulty());

            jsonObject.put("exercise",exercise);
            jsonObject.put("question",questionMap);
        }

        return ResultDto.buildSuccessData(QuestionRes.getCode(), jsonObject);
    }


    /**
     * 通过eid来获取该编程题目的初始模板
     */
    @GetMapping("/getQuestionTemplate/student/{exerciseId}")
    public ResultDto<String> getCodeTemplateByEid(@PathVariable("exerciseId") Long exerciseId)  {
        String studentAnswer = questionService.getCodeTemplateByExerciseId(exerciseId);
        studentAnswer = studentAnswer.replaceAll("[\\w\\W]*####AV_DisplayArea_BEGIN:?\\d*-*\n?", "").replaceAll("\n?####AV_DisplayArea_END[\\w\\W]*", "");
        return ResultDto.buildSuccessData(Base64Util.encodeString(studentAnswer));
    }

    /**
     * 通过eid来获取该编程题目的初始模板
     */
    @GetMapping("/getQuestionTemplate/lab/student/{exerciseId}")
    public ResultDto<List<FileDto>> getLabTemplateByEid(@PathVariable("exerciseId") Long exerciseId) throws DocumentException {
        List<FileDto> studentAnswer = labQuestionService.getLabTemplateByExerciseId(exerciseId);
        return ResultDto.buildSuccessData(Base64Util.encodeList(studentAnswer));
    }
}
