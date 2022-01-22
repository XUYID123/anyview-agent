package com.anyview.gdb.controller;

import com.anyview.debugger.core.CodeHandler;
import com.anyview.debugger.core.dto.BreakPointOrWatchpointFormat;
import com.anyview.debugger.core.dto.CompileFormat;
import com.anyview.debugger.core.dto.ExeInputFormat;
import com.anyview.debugger.core.dto.RunFormat;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.io.UnsupportedEncodingException;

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
@RequestMapping("/code")
public class CodeController {

    @Resource
    private DebugService debugService;

    @Resource
    private ExerciseService exerciseService;

    @PostConstruct
    public void init(){
        CodeHandler.cleanAllFiles();
    }

    /**
     * 初始化CodeHandler
     * @param languageId 编程语言类型id
     * @param token token
     * @return ResultDto
     */
    @PutMapping("/init")
    public ResultDto<?> init(@RequestParam("languageId") Integer languageId, @RequestHeader("token")String token){
        UserInfo currentUser = CurrentUserInfo.get();
        log.info("用户({})","姓名:" + currentUser.getName() + ",ID:" + currentUser.getId());
        return debugService.executeInitDebugger(languageId, token);
    }

    /**
     * 释放CodeHandler资源
     * @param token token
     * @return ResultDto
     */
    @PostMapping("/release")
    public ResultDto<?> release(@RequestHeader("token")String token){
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

    /**
     * 编译
     * @param compileFormat 编译信息
     * @param token token
     * @return ResultDto
     * @throws TransformerConfigurationException TransformerConfigurationException
     */
    @PostMapping("/compile")
    public ResultDto<?> compile(CompileFormat compileFormat, @RequestHeader("token")String token) throws TransformerConfigurationException {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        ResultDto<?> resultDto = debugService.executeCompile(compileFormat, token);
        log.info("END,用户({})",userInfoLogString);
        return resultDto;
    }

    /**
     * 成组运行
     * @param runFormat 运行信息
     * @param token token
     * @return ResultDto
     */
    @PostMapping("/runGroup")
    public ResultDto<?> runGroup(RunFormat runFormat, @RequestHeader("token")String token){
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        ResultDto<?> resultDto = debugService.executeRunGroup(runFormat, token);
        log.info("END,用户({})",userInfoLogString);
        return resultDto;
    }

    /**
     * 获取练习未通过测试的数据集
     * @param eID 练习id
     * @return ResultDto
     */
    @GetMapping("/errorOrder")
    public ResultDto<?> getErrorOrder(Integer eID) {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return exerciseService.getErrorOrder(eID);
    }

    /**
     * 启用或禁用练习未通过测试的数据集
     * @param order 数据组次
     * @param action "disable"：禁用；"enable"：启用；"remove"：移除
     * @param eID 做题练习id
     * @param token token
     * @return ResultDto
     */
    @PostMapping("/handleErrorOrder")
    public ResultDto<?> handleErrorOrder(String order, String action, Integer eID, @RequestHeader("token")String token) {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return exerciseService.handleErrorOrder(order, action, eID, token);
    }

    /**
     * 学生练习保存代码
     * @param eID 做题练习id
     * @param studentCode 代码
     * @return ResultDto<JSONObject>
     * @throws TransformerConfigurationException TransformerConfigurationException
     * @throws UnsupportedEncodingException UnsupportedEncodingException
     */
    @PostMapping("/saveStudentCode")
    public ResultDto<?> saveStudentCode(Integer eID, String studentCode) throws TransformerConfigurationException, UnsupportedEncodingException {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        return exerciseService.saveStudentCode(eID, studentCode);
    }

    /**
     * 获取练习通过的代码
     * @param eID 练习id
     * @param type 0-首次通过的代码，1-上一次通过的代码
     * @return ResultDto
     */
    @GetMapping("/pastCode")
    public ResultDto<?> getPastCode(Integer eID, Integer type) {
        return exerciseService.getPastCode(eID, type);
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

    /**
     * 程序输入
     * @param exeInputFormat 程序输入信息
     * @param token token
     * @return ResultDto
     */
    @PostMapping("/exeInput")
    public ResultDto<?> exeInput(ExeInputFormat exeInputFormat, @RequestHeader("token")String token) {
        exeInputFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeExeInput(exeInputFormat, token);
    }

    /**
     * 中断程序输入
     * @param token token
     * @return ResultDto
     */
    @PostMapping("/interruptInput")
    public ResultDto<?> interruptInput(@RequestHeader("token")String token) {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("START,用户({})",userInfoLogString);
        return debugService.executeInterruptInput(token);
    }

}
