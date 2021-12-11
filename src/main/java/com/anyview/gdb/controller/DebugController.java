package com.anyview.gdb.controller;

import com.anyview.debugger.core.CodeHandler;
import com.anyview.debugger.core.dto.*;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;

import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.getHandlerOfToken;

/**
 * @author junfu
 * @description
 * @date 2021/9/8
 * @Modified By: ShallCanyon
 * @Modified at: 2021-11-4 16:08
 * @Modified By: oujiajun
 * @Modified at: 2021-12-8 16:57
 * */
@Slf4j
@RestController
@RequestMapping("/debug")
public class DebugController {

    @Resource
    private DebugService debugService;

    @PostConstruct
    public void init(){
        CodeHandler.cleanAllFiles();
    }

    @PutMapping("/initDebug")
    public ResultDto<?> initDebug(@RequestParam("languageId") Integer languageId, @RequestHeader("token")String token){
        UserInfo currentUser = CurrentUserInfo.get();
        log.info("用户({})","姓名:" + currentUser.getName() + ",ID:" + currentUser.getId());
        return debugService.executeInitDebugger(languageId, token);
    }

    @PostMapping("/release")
    public ResultDto<?> releaseCodeService(@RequestHeader("token")String token){
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("用户({})",userInfoLogString);
        CodeHandler codeHandler = getHandlerOfToken(token);
        if (codeHandler != null) {
            codeHandler.cleanFiles();
            log.info("成功释放用户({})的codeHandler",userInfoLogString);
        } else {
            log.info("无需释放用户({})的codeHandler,数据已经被清除",userInfoLogString);
        }
        return ResultDto.buildSuccessResult();
    }

    @PostMapping("/start")
    public ResultDto<?> startDebugger(DebugFormat debugFormat, @RequestHeader("token")String token){
        debugFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("用户({})",userInfoLogString);
        return debugService.executeStartDebug(debugFormat, token);
    }

    @PostMapping("/nextStep")
    public ResultDto<?> nextStep(NextStepFormat nextStepFormat, @RequestHeader("token")String token){
        nextStepFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("用户({})",userInfoLogString);
        return debugService.executeNextStep(nextStepFormat, token);
    }

    @PostMapping("/quitDebug")
    public ResultDto<?> quitDebug(QuitDebugFormat quitDebugFormat, @RequestHeader("token")String token){
        quitDebugFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("用户({})",userInfoLogString);
        return debugService.executeQuitDebug(quitDebugFormat, token);
    }

    @PostMapping("/compile")
    public ResultDto<?> compile(CompileFormat compileFormat, @RequestHeader("token")String token) throws TransformerConfigurationException {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        ResultDto<?> resultDto = debugService.executeCompile(compileFormat, token);
        log.info("END,用户({})",userInfoLogString);
        return resultDto;
    }

    @PostMapping("/runGroup")
    public ResultDto<?> runGroup(RunFormat runFormat, @RequestHeader("token")String token){
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        ResultDto<?> resultDto = debugService.executeRunGroup(runFormat, token);
        log.info("END,用户({})",userInfoLogString);
        return resultDto;
    }

    @PostMapping("/changeBreakPoint")
    public ResultDto<?> changeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat, @RequestHeader("token")String token){
        breakPointOrWatchpointFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeChangeBreakPoint(breakPointOrWatchpointFormat, token);
    }

    @PostMapping("/getFollowVariate")
    public ResultDto<?> getFollowVariate(String name,@RequestHeader("token")String token){
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeGetFollowVariate(name, token);
    }

    @PostMapping("/setWatchPoint")
    public ResultDto<?> setWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat,@RequestHeader("token")String token){
        breakPointOrWatchpointFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        String id = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        log.info("http-gdb-[{}]：设置观察点",id);
        return debugService.executeSetWatchPoint(breakPointOrWatchpointFormat, token);
    }

    @PostMapping("/saveStudentCode")
    public ResultDto<?> saveStudentCode(Integer eID, String studentCode) throws TransformerConfigurationException {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeSaveStudentCode(eID, studentCode);
    }

    @PostMapping("/getErrorOrder")
    public ResultDto<?> getErrorOrder(Integer eID) {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);;
        return debugService.executeGetErrorOrder(eID);
    }

    @PostMapping("/handleErrorOrder")
    public ResultDto<?> handleErrorOrder(String order, String action, Integer eID, @RequestHeader("token")String token) {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeHandleErrorOrder(order, action, eID, token);
    }

    @PostMapping("/getPastCode")
    public ResultDto<?> getPastCode(Integer eID, Integer type) {
        return debugService.executeGetPastCode(eID, type);
    }

    @PostMapping("/getBreakpoints")
    public ResultDto<?> getBreakpoints(Integer eID) {
        return debugService.executeGetBreakpoints(eID);
    }

//    @PostMapping("/interruptCompile")
//    public ResultDto<?> interruptCompile() {
//        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
//        log.info("http-gdb-[{}]：终止编译",sId);
//        getCodeServiceFromCache(sId).interruptCompile();
//        return ResultDto.buildSuccessMessage("终止编译成功！");
//    }
//
//    @PostMapping("/interruptRun")
//    public ResultDto<?> interruptRun() {
//        Long userId = GdbApplicationHelper.getCurrentUserInfo().getId();
//        String sId = DigestUtils.md5Hex(userId.toString());
//        log.info("http-gdb-[{}]：终止运行",sId);
//        getCodeServiceFromCache(sId).interruptRun();
//        return ResultDto.buildSuccessMessage("终止运行成功！");
//    }

    @PostMapping("/exeInput")
    public ResultDto<?> exeInput(ExeInputFormat exeInputFormat, @RequestHeader("token")String token) {
        exeInputFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeExeInput(exeInputFormat, token);
    }

    @PostMapping("/interruptInput")
    public ResultDto<?> interruptInput(@RequestHeader("token")String token) {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeInterruptInput(token);
    }

}
