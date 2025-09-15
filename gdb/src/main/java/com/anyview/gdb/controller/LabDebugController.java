package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.aop.annotation.DecodeBase64;
import com.anyview.gdb.aop.annotation.UpdateLastDebugTime;
import com.anyview.gdb.aop.annotation.UpdateXdbLastOperateTime;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.LabDebugService;
import com.anyview.gdb.utils.DecodeUtil;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.dto.codeData.WatchPointInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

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
    @UpdateXdbLastOperateTime
    @UpdateLastDebugTime
    @DecodeBase64(includeFields = {"breakPointInfo.codeContent"})
    public ResultDto<?> startDebugger(@RequestBody DebugInfo debugInfo){
       // debugInfo.setBreakPointInfo(DecodeUtil.decodeList(debugInfo.getBreakPointInfo()));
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
    @UpdateXdbLastOperateTime
    @UpdateLastDebugTime
    public ResultDto<?> nextStep(NextStepInfo nextStepInfo){
        nextStepInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labDebugService.executeNextStep(nextStepInfo);
    }

    /**
     * 跳出当前函数
     * @param skipOutInfo skipOutInfo
     * @return ResultDto
     */
    @PostMapping("/skipOut")
    @XdbControllerLog(description = "用户请求跳出当前函数")
    @UpdateXdbLastOperateTime
    @UpdateLastDebugTime
    public ResultDto<?> skipOut(SkipOutInfo skipOutInfo){
        skipOutInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labDebugService.executeSkipOut(skipOutInfo);
    }

    @PostMapping("/restart")
    @XdbControllerLog(description = "用户请求重新开启调试")
    @UpdateXdbLastOperateTime
    @UpdateLastDebugTime
    public ResultDto<?> restartDebug(RestartInfo restartInfo) {
        restartInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labDebugService.executeRestartDebug(restartInfo);
    }

    /**
     * 终止调试
     * @param quitDebugInfo 终止调试信息
     * @return ResultDto
     */
    @PostMapping("/quit")
    @XdbControllerLog(description = "用户请求终止调试操作")
    @UpdateXdbLastOperateTime
    public ResultDto<?> quitDebug(QuitDebugInfo quitDebugInfo){
        quitDebugInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labDebugService.executeQuitDebug(quitDebugInfo);
    }

    /**
     * 继续展开变量信息
     * @param name 变量名称
     * @return ResultDto
     */
    @GetMapping("/followVariate")
    @XdbControllerLog(description = "用户请求继续展开变量信息操作")
    @UpdateXdbLastOperateTime
    @UpdateLastDebugTime
    public ResultDto<?> getFollowVariate(String name){
        return labDebugService.executeGetFollowVariate(name);
    }

    /**
     * 增加或删除观察点
     * @param watchPointInfo 观察点信息
     * @return ResultDto
     */
    @PostMapping("/setWatchPoint")
    @XdbControllerLog(description = "用户请求修改观察点操作")
    @UpdateXdbLastOperateTime
    @UpdateLastDebugTime
    public ResultDto<?> setWatchPoint(@RequestBody WatchPointInfo watchPointInfo){
        watchPointInfo.setTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labDebugService.executeSetWatchPoint(watchPointInfo);
    }

    /**
     * 获取练习(做题)代码中的断点
     * @param labExerciseId 练习(做题)ID
     * @return ResultDto
     */
    @GetMapping("/breakPoints")
    @XdbControllerLog(description = "用户请求获取代码中断点操作")
    public ResultDto<?> getBreakpoints(Long labExerciseId) {
        return labDebugService.getBreakpoints(labExerciseId);
    }

    /**
     * 修改练习(做题)代码中的断点
     * @param breakPointInfo 断点信息
     * @return 统一返回
     */
    @PutMapping("/breakPoints")
    @XdbControllerLog(description = "用户请求修改代码中断点操作")
    public ResultDto<?> changeBreakPoint(@RequestBody BreakPointInfo breakPointInfo){
        breakPointInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labDebugService.executeChangeBreakPoint(breakPointInfo);
    }
}
