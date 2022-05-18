package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.dto.DebugFormat;
import com.anyview.gdb.utils.debugger.core.dto.NextStepFormat;
import com.anyview.gdb.utils.debugger.core.dto.QuitDebugFormat;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @author ojj
 */
@Slf4j
@RestController
@RequestMapping("/debug/lab")
public class LabDebugController {

    @Resource
    DebugService debugService;

    @Resource
    ExerciseService exerciseService;

    /**
     * 开始调试
     * @param debugFormat 调试信息
     * @return ResultDto
     */
    @PostMapping("/start")
    @XdbControllerLog(description = "用户请求开始调试操作")
    public ResultDto<?> startDebugger(DebugFormat debugFormat){
        debugFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return debugService.executeStartDebug(debugFormat);
    }

    /**
     * 下一行，跳入自定义函数;下一行;继续调试(共用该接口)
     * @param nextStepFormat 跳步信息
     * @return ResultDto
     */
    @PostMapping("/nextStep")
    @XdbControllerLog(description = "用户请求调试下一行/继续调试操作")
    public ResultDto<?> nextStep(NextStepFormat nextStepFormat){
        nextStepFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return debugService.executeNextStep(nextStepFormat);
    }

    /**
     * 终止调试
     * @param quitDebugFormat 终止调试信息
     * @return ResultDto
     */
    @PostMapping("/quit")
    @XdbControllerLog(description = "用户请求终止调试操作")
    public ResultDto<?> quitDebug(QuitDebugFormat quitDebugFormat){
        quitDebugFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return debugService.executeQuitDebug(quitDebugFormat);
    }

}
