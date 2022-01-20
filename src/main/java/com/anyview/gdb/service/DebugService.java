package com.anyview.gdb.service;

import com.anyview.debugger.core.dto.*;
import com.anyview.dto.ResultDto;

import javax.xml.transform.TransformerConfigurationException;


public interface DebugService {

    /**
     * 执行调试初始化
     * @param languageId 调试题目的语言id
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeInitDebugger(Integer languageId, String token);

    /**
     * 执行练习(回答)编译
     * @param compileFormat 编译信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeCompile(CompileFormat compileFormat, String token) throws TransformerConfigurationException;

    /**
     * 执行运行
     * @param runFormat 运行信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeRunGroup(RunFormat runFormat, String token);

    /**
     * 执行开始调试
     * @param debugFormat 调试信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeStartDebug(DebugFormat debugFormat, String token);

    /**
     * 执行调试下一步
     * @param nextStepFormat nextStepFormat
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeNextStep(NextStepFormat nextStepFormat, String token);

    /**
     * 执行退出调试
     * @param quitDebugFormat 退出调试信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeQuitDebug(QuitDebugFormat quitDebugFormat, String token);

    /**
     * 执行改变断电
     * @param breakPointOrWatchpointFormat 断电或观察点信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeChangeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat, String token);

    /**
     * 执行获取展开变量信息
     * @param name 名称
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeGetFollowVariate(String name, String token);

    /**
     * 执行设置观察点
     * @param breakPointOrWatchpointFormat 断点或观察点信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeSetWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat, String  token);

    /**
     * ?
     * @param exeInputFormat ?
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeExeInput(ExeInputFormat exeInputFormat, String token);

    /**
     * 执行终止程序输入
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeInterruptInput(String token);
}
