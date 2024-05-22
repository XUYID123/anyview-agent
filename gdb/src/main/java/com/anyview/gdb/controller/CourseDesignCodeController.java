package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.aop.annotation.UpdateXdbLastOperateTime;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.CourseDesignCodeService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CompileInfoCourseDesign;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.RunInfoCourseDesign;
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
 * @author 王子晴
 * @create 2023-10-23-17:12
 * 课程设计的coderController
 */
@Slf4j
@RestController
@RequestMapping("/code/courseDesign")
public class CourseDesignCodeController {

    @Resource
    private CourseDesignCodeService courseDesignCodeService;

    @PostMapping("/compile")
    @XdbControllerLog(description = "用户请求执行编译操作")
    @UpdateXdbLastOperateTime
    public ResultDto<?> compile(@RequestBody CompileInfoCourseDesign compileInfo) throws TransformerConfigurationException {
        return courseDesignCodeService.executeCompile(compileInfo);
    }

    @PostMapping("/run")
    @XdbControllerLog(description = "用户请求执行编译操作")
    @UpdateXdbLastOperateTime
    public ResultDto<?> run(@RequestBody RunInfoCourseDesign runInfo) throws TransformerConfigurationException {
        return courseDesignCodeService.executeRun(runInfo);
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
        return courseDesignCodeService.executeExeInput(exeInputInfo);
    }

    /**
     * 中断程序输入
     * @return ResultDto
     */
    @PostMapping("/interruptInput")
    @XdbControllerLog(description = "用户请求执行中断程序输入操作")
    @UpdateXdbLastOperateTime
    public ResultDto<?> interruptInput() {
        return courseDesignCodeService.executeInterruptInput();
    }


}
