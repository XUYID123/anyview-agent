package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CompileInfoCourseDesign;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.RunInfoCourseDesign;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.ExeInputInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;

import javax.xml.transform.TransformerConfigurationException;

/**
 * @author 王子晴
 * @create 2023-10-23-13:00
 */
public interface CourseDesignCodeService {

    /**
     * 执行调试初始化
     * @param languageId 调试题目的语言id
     * @return 统一返回
     */
    ResultDto<?> executeInitDebugger(Integer languageId);

    /**
     * 执行练习(回答)编译
     * @param compileFormat 编译信息
     * @return 统一返回
     */
    ResultDto<?> executeCompile(CompileInfoCourseDesign compileFormat) throws TransformerConfigurationException;

    /**
     * 执行运行
     * @param runFormat 运行信息
     * @return 统一返回
     */
    ResultDto<?> executeRun(RunInfoCourseDesign runFormat) throws TransformerConfigurationException;

    /**
     * 程序输入
     * @param exeInputInfo 程序输入
     * @return 统一返回
     */
    ResultDto<?> executeExeInput(ExeInputInfo exeInputInfo);

    /**
     * 执行终止程序输入
     * @return 统一返回
     */
    ResultDto<?> executeInterruptInput();
    
}
