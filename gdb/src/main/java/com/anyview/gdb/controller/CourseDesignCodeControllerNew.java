package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.aop.annotation.UpdateXdbLastOperateTime;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.CourseDesignCodeService;
import com.anyview.gdb.service.CourseDesignCodeServiceNew;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CourseDesignCompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;

/**
 * @author: lintao
 * @date: 2024/5/11 21:37
 * @description:
 */
@Slf4j
@RestController
@RequestMapping("/code/courseDesignNew")
public class CourseDesignCodeControllerNew {

    @Resource
    private CourseDesignCodeServiceNew courseDesignCodeService;

    @PostMapping("/compile")
    @XdbControllerLog(description = "用户请求执行编译操作")
    @UpdateXdbLastOperateTime
    public ResultDto<?> compile(@RequestBody CourseDesignCompileInfo compileInfo) throws TransformerConfigurationException {
        return courseDesignCodeService.executeCompile(compileInfo);
    }
/*
    @PostMapping("/run")
    @XdbControllerLog(description = "用户请求执行编译操作")
    @UpdateXdbLastOperateTime
    public ResultDto<?> run(@RequestBody RunInfo runInfo) throws TransformerConfigurationException {
        return courseDesignCodeService.executeRun(runInfo);
    }
    */


}
