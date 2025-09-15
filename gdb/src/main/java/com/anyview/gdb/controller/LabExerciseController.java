package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.aop.annotation.DecodeBase64;
import com.anyview.gdb.dto.LabExerciseCodeInfo;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.LabExerciseService;
import com.anyview.gdb.utils.DecodeUtil;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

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
     * @param labExerciseCodeInfo 做题数据id与代码信息
     * @return ResultDto<JSONObject>
     */
    @PostMapping("/saveCode")
    @XdbControllerLog(description = "用户请求保存代码操作")
    @DecodeBase64(includeFields = {"codeInfo.codeContent"})
    public ResultDto<?> saveCode(@RequestBody LabExerciseCodeInfo labExerciseCodeInfo) {
        //labExerciseCodeInfo.setCodeInfo(DecodeUtil.decodeList(labExerciseCodeInfo.getCodeInfo()));
        return labExerciseService.saveCode(labExerciseCodeInfo.getLabExerciseId(),
                labExerciseCodeInfo.getCodeInfo(),
                GdbApplicationHelper.getCurrentUserInfo().isTeacher());
    }

    /**
     * 获取练习的代码
     * @param labExerciseId 练习id
     * @return ResultDto
     */
    @GetMapping("/getCode")
    @XdbControllerLog(description = "用户请求获取已通过代码操作")
    public ResultDto<?> getCode(Long labExerciseId) {
        return labExerciseService.getCode(labExerciseId);
    }

}
