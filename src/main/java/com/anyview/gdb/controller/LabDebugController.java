package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.service.LabDebugService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.dto.lab.DebugInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.NextStepInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.QuitDebugInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    LabDebugService labDebugService;

    /**
     * 开始调试
     * @param debugInfo 调试信息
     * @return ResultDto
     */
    @PostMapping("/start")
    @XdbControllerLog(description = "用户请求开始调试操作")
    public ResultDto<?> startDebugger(@RequestBody DebugInfo debugInfo){
        debugInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labDebugService.executeStartDebug(debugInfo);
    }

    /**
     * 下一行，跳入自定义函数;下一行;继续调试(共用该接口)
     * @param nextStepInfo 跳步信息
     * @return ResultDto
     */
    @PostMapping("/nextStep")
    @XdbControllerLog(description = "用户请求调试下一行/继续调试操作")
    public ResultDto<?> nextStep(NextStepInfo nextStepInfo){
        nextStepInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labDebugService.executeNextStep(nextStepInfo);
    }

    /**
     * 终止调试
     * @param quitDebugInfo 终止调试信息
     * @return ResultDto
     */
    @PostMapping("/quit")
    @XdbControllerLog(description = "用户请求终止调试操作")
    public ResultDto<?> quitDebug(QuitDebugInfo quitDebugInfo){
        quitDebugInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labDebugService.executeQuitDebug(quitDebugInfo);
    }

}
