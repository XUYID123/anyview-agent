package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.aop.annotation.DecodeBase64;
import com.anyview.gdb.aop.annotation.UpdateXdbLastOperateTime;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.LabCodeService;
import com.anyview.gdb.utils.DecodeUtil;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.ExeInputInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;

/**
 * @author 欧家骏
 * @date 2022/5/6
 */
@Slf4j
@RestController
@RequestMapping("/code/lab")
public class LabCodeController {

    @Resource
    private LabCodeService labCodeService;

    @PostMapping("/compile")
    @XdbControllerLog(description = "用户请求执行编译操作")
    @UpdateXdbLastOperateTime
    @DecodeBase64(includeFields = {"codeInfos.codeContent"})
    public ResultDto<?> compile(@RequestBody CompileInfo compileInfo) throws TransformerConfigurationException {
        //compileInfo.setCodeInfos(DecodeUtil.decodeList(compileInfo.getCodeInfos()));
        return labCodeService.executeCompile(compileInfo);
    }

    @PostMapping("/run")
    @XdbControllerLog(description = "用户请求执行编译操作")
    @UpdateXdbLastOperateTime
    @DecodeBase64(includeFields = {"codeInfos.codeContent"})
    public ResultDto<?> run(@RequestBody RunInfo runInfo) throws TransformerConfigurationException {
        //runInfo.setCodeInfos(DecodeUtil.decodeList(runInfo.getCodeInfos()));
        return labCodeService.executeRun(runInfo);
    }
    /**
     * 程序输入
     * @param exeInputInfo 程序输入信息
     * @return ResultDto
     */
    @PostMapping("/exeInput")
    @XdbControllerLog(description = "用户请求执行程序输入操作")
    @UpdateXdbLastOperateTime
    public ResultDto<?> exeInput(ExeInputInfo exeInputInfo) {
        exeInputInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        return labCodeService.executeExeInput(exeInputInfo);
    }

    /**
     * 中断程序输入
     * @return ResultDto
     */
    @PostMapping("/interruptInput")
    @XdbControllerLog(description = "用户请求执行中断程序输入操作")
    @UpdateXdbLastOperateTime
    public ResultDto<?> interruptInput() {
        return labCodeService.executeInterruptInput();
    }
}
