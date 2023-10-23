package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.utils.debugger.core.dto.CompileFormat;
import com.anyview.gdb.utils.debugger.core.dto.ExeInputFormat;
import com.anyview.gdb.utils.debugger.core.dto.RunFormat;
import com.anyview.gdb.utils.debugger.core.dto.basic.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.basic.ExeInputInfo;
import com.anyview.gdb.utils.debugger.core.dto.basic.RunInfo;

import javax.xml.transform.TransformerConfigurationException;

/**
 * @author 欧家骏
 * @date 2022/3/23
 */
public interface LabCodeService {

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
    ResultDto<?> executeCompile(CompileInfo compileFormat) throws TransformerConfigurationException;

    /**
     * 执行运行
     * @param runFormat 运行信息
     * @return 统一返回
     */
    ResultDto<?> executeRun(RunInfo runFormat) throws TransformerConfigurationException;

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
