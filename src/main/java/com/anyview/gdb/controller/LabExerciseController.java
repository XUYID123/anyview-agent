package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.entity.CodeContent;
import com.anyview.gdb.dto.CodeInfo;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.LabExerciseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author ojj
 */
@Slf4j
@RestController
@RequestMapping("/exercise/lab")
public class LabExerciseController {

    @Resource
    LabExerciseService labExerciseService;

    /**
     * 学生练习保存代码
     * @param labExerciseId 做题练习id
     * @param codeInfo 代码
     * @return ResultDto<JSONObject>
     */
    @PostMapping("/saveCode")
    @XdbControllerLog(description = "用户请求保存代码操作")
    public ResultDto<?> saveStudentCode(Long labExerciseId, List<CodeInfo> codeInfo) {
        return labExerciseService.saveCode(labExerciseId, codeInfo);
    }

    /**
     * 获取练习通过的代码
     * @param labExerciseId 练习id
     * @return ResultDto
     */
    @GetMapping("/getCode")
    @XdbControllerLog(description = "用户请求获取已通过代码操作")
    public ResultDto<?> getPastCode(Long labExerciseId) {
        return labExerciseService.getCode(labExerciseId);
    }

}
