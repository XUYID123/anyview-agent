package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CourseDesignCompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CourseDesignRunInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;

import javax.xml.transform.TransformerConfigurationException;

/**
 * @author: lintao
 * @date: 2024/5/11 21:38
 * @description:
 */
public interface CourseDesignCodeServiceNew {
    /**
     * 执行练习(回答)编译
     * @param compileFormat 编译信息
     * @return 统一返回
     */
    ResultDto<?> executeCompile(CourseDesignCompileInfo compileFormat) throws TransformerConfigurationException;



    ResultDto<?> executeRun(CourseDesignCompileInfo runInfo) throws TransformerConfigurationException;


}
