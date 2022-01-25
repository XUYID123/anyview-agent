package com.anyview.gdb.controller;

import com.anyview.debugger.core.dto.BreakPointOrWatchpointFormat;
import com.anyview.debugger.core.dto.DebugFormat;
import com.anyview.debugger.core.dto.NextStepFormat;
import com.anyview.debugger.core.dto.QuitDebugFormat;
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
     * @param token token
     * @return ResultDto
     */
    @PostMapping("/start")
    public ResultDto<?> startDebugger(DebugFormat debugFormat, @RequestHeader("token")String token){
        debugFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("用户({})",userInfoLogString);
        return debugService.executeStartDebug(debugFormat, token);
    }

    /**
     * 下一行，跳入自定义函数;下一行;继续调试(共用该接口)
     * @param nextStepFormat 跳步信息
     * @param token token
     * @return ResultDto
     */
    @PostMapping("/nextStep")
    public ResultDto<?> nextStep(NextStepFormat nextStepFormat, @RequestHeader("token")String token){
        nextStepFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("用户({})",userInfoLogString);
        return debugService.executeNextStep(nextStepFormat, token);
    }

    /**
     * 终止调试
     * @param quitDebugFormat 终止调试信息
     * @param token token
     * @return ResultDto
     */
    @PostMapping("/quit")
    public ResultDto<?> quitDebug(QuitDebugFormat quitDebugFormat, @RequestHeader("token")String token){
        quitDebugFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("用户({})",userInfoLogString);
        return debugService.executeQuitDebug(quitDebugFormat, token);
    }

    /**
     * 继续展开变量信息
     * @param name 变量名称
     * @param token token
     * @return ResultDto
     */
    @GetMapping("/followVariate")
    public ResultDto<?> getFollowVariate(String name,@RequestHeader("token")String token){
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeGetFollowVariate(name, token);
    }

    /**
     * 增加或删除观察点
     * @param breakPointOrWatchpointFormat 观察点信息
     * @param token token
     * @return ResultDto
     */
    @PostMapping("/setWatchPoint")
    public ResultDto<?> setWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat,@RequestHeader("token")String token){
        breakPointOrWatchpointFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        String id = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        log.info("http-gdb-[{}]：设置观察点",id);
        return debugService.executeSetWatchPoint(breakPointOrWatchpointFormat, token);
    }

    /**
     * 获取练习(做题)代码中的断点
     * @param eID 练习(做题)ID
     * @return ResultDto
     */
    @GetMapping("/breakPoints")
    public ResultDto<?> getBreakpoints(Integer eID) {
        return exerciseService.getBreakpoints(eID);
    }

    /**
     * 修改练习(做题)代码中的断点
     * @param breakPointOrWatchpointFormat 断点信息
     * @param token token
     * @return ResultDto
     */
    @PutMapping("/breakPoints")
    public ResultDto<?> changeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat, @RequestHeader("token")String token){
        breakPointOrWatchpointFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeChangeBreakPoint(breakPointOrWatchpointFormat, token);
    }

}
