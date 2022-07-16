package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.utils.debugger.core.dto.*;
import com.anyview.gdb.utils.debugger.core.dto.lab.InitInfo;

import javax.xml.transform.TransformerConfigurationException;

/**
 * @author 欧家骏
 * @date 2022/3/23
 */
public interface CodeService {

    /**
     * 执行调试初始化
     * @param languageId 调试题目的语言id
     * @return 统一返回
     */
    ResultDto<?> executeInitDebugger(InitInfo initInfo);

    /**
     * 执行练习(回答)编译
     * @param compileFormat 编译信息
     * @return 统一返回
     */
    ResultDto<?> executeCompile(CompileFormat compileFormat) throws TransformerConfigurationException;

    /**
     * 执行运行
     * @param runFormat 运行信息
     * @return 统一返回
     */
    ResultDto<?> executeRunGroup(RunFormat runFormat) throws TransformerConfigurationException;

    /**
     * ?
     * @param exeInputFormat 程序输入
     * @return 统一返回
     */
    ResultDto<?> executeExeInput(ExeInputFormat exeInputFormat);

    /**
     * 执行终止程序输入
     * @return 统一返回
     */
    ResultDto<?> executeInterruptInput();
}
