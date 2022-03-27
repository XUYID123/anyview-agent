package com.anyview.gdb.controller;

import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.utils.debugger.core.dto.BreakPointOrWatchpointFormat;
import com.anyview.gdb.utils.debugger.core.dto.DebugFormat;
import com.anyview.gdb.utils.debugger.core.dto.NextStepFormat;
import com.anyview.gdb.utils.debugger.core.dto.QuitDebugFormat;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * @author oujiajun
 */
@Slf4j
@RestController
@RequestMapping("/debug")
public class DebugController {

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
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("startDebugger|用户({})",userInfoLogString);
        log.info("exercise:{}", debugFormat.getEID());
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
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("nextStep|用户({})",userInfoLogString);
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
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("quitDebug|用户({})",userInfoLogString);
        return debugService.executeQuitDebug(quitDebugFormat);
    }

    /**
     * 继续展开变量信息
     * @param name 变量名称
     * @return ResultDto
     */
    @GetMapping("/followVariate")
    @XdbControllerLog(description = "用户请求继续展开变量信息操作")
    public ResultDto<?> getFollowVariate(String name){
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("getFollowVariate|START,用户({})",userInfoLogString);
        return debugService.executeGetFollowVariate(name);
    }

    /**
     * 增加或删除观察点
     * @param breakPointOrWatchpointFormat 观察点信息
     * @return ResultDto
     */
    @PostMapping("/setWatchPoint")
    @XdbControllerLog(description = "用户请求修改观察点操作")
    public ResultDto<?> setWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat){
        breakPointOrWatchpointFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        String id = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        log.info("setWatchPoint|exerciseId:{},设置观察点",id);
        return debugService.executeSetWatchPoint(breakPointOrWatchpointFormat);
    }

    /**
     * 获取练习(做题)代码中的断点
     * @param eID 练习(做题)ID
     * @return ResultDto
     */
    @GetMapping("/breakPoints")
    @XdbControllerLog(description = "用户请求获取代码中断点操作")
    public ResultDto<?> getBreakpoints(Integer eID) {
        return exerciseService.getBreakpoints(eID);
    }

    /**
     * 修改练习(做题)代码中的断点
     * @param breakPointOrWatchpointFormat 断点信息
     * @return ResultDto
     */
    @PutMapping("/breakPoints")
    @XdbControllerLog(description = "用户请求修改代码中断点操作")
    public ResultDto<?> changeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat){
        breakPointOrWatchpointFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("changeBreakPoint|START,用户({})",userInfoLogString);
        return debugService.executeChangeBreakPoint(breakPointOrWatchpointFormat);
    }

}
