package com.anyview.gdb.controller;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.CodeService;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.CompileFormat;
import com.anyview.gdb.utils.debugger.core.dto.ExeInputFormat;
import com.anyview.gdb.utils.debugger.core.dto.RunFormat;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;

import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.*;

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
@RequestMapping("/code")
public class CodeController {

    @Resource
    private DebugService debugService;

    @Resource
    private CodeService codeService;

    @PostConstruct
    public void init(){
        CodeHandler.cleanAllFiles();
    }

    /**
     * 初始化CodeHandler
     * @param languageId 编程语言类型id
     * @return ResultDto
     */
    @PutMapping("/init")
    @XdbControllerLog(description = "用户请求初始化CodeHandler")
    public ResultDto<?> init(@RequestParam("languageId") Integer languageId){
        UserInfo currentUser = CurrentUserInfo.get();
        log.info("init|用户({})","姓名:" + currentUser.getName() + ",ID:" + currentUser.getId());
        return codeService.executeInitDebugger(languageId);
    }

    /**
     * 释放CodeHandler资源
     * @return ResultDto
     */
    @PostMapping("/release")
    @XdbControllerLog(description = "用户请求释放CodeHandler资源")
    public ResultDto<?> release(){
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("release|用户({})",userInfoLogString);
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (codeHandler != null) {
            codeHandler.cleanFiles();
            log.info("成功释放用户({})的codeHandler",userInfoLogString);
        } else {
            log.info("无需释放用户({})的codeHandler,数据已经被清除",userInfoLogString);
        }
        return ResultDto.buildSuccessResult();
    }

    /**
     * 编译
     * @param compileFormat 编译信息
     * @return ResultDto
     * @throws TransformerConfigurationException TransformerConfigurationException
     */
    @PostMapping("/compile")
    @XdbControllerLog(description = "用户请求执行编译操作")
    public ResultDto<?> compile(CompileFormat compileFormat) throws TransformerConfigurationException {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("compile|START,用户({})",userInfoLogString);
        ResultDto<?> resultDto = codeService.executeCompile(compileFormat);
        log.info("compile|END,用户({})",userInfoLogString);
        return resultDto;
    }

    /**
     * 成组运行
     * @param runFormat 运行信息
     * @return ResultDto
     */
    @PostMapping("/runGroup")
    @XdbControllerLog(description = "用户请求执行成组运行操作")
    public ResultDto<?> runGroup(RunFormat runFormat){
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("runGroup|START,用户({})",userInfoLogString);
        ResultDto<?> resultDto = codeService.executeRunGroup(runFormat);
        log.info("runGroup|END,用户({})",userInfoLogString);
        return resultDto;
    }

    /**
     * 程序输入
     * @param exeInputFormat 程序输入信息
     * @return ResultDto
     */
    @PostMapping("/exeInput")
    @XdbControllerLog(description = "用户请求执行程序输入操作")
    public ResultDto<?> exeInput(ExeInputFormat exeInputFormat) {
        exeInputFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("exeInput|START,用户({})",userInfoLogString);
        return codeService.executeExeInput(exeInputFormat);
    }

    /**
     * 中断程序输入
     * @return ResultDto
     */
    @PostMapping("/interruptInput")
    @XdbControllerLog(description = "用户请求执行中断程序输入操作")
    public ResultDto<?> interruptInput() {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("interruptInput|START,用户({})",userInfoLogString);
        return codeService.executeInterruptInput();
    }

}
