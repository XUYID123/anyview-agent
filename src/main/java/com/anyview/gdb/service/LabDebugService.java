package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.utils.debugger.core.dto.BreakPointOrWatchpointFormat;
import com.anyview.gdb.utils.debugger.core.dto.DebugFormat;
import com.anyview.gdb.utils.debugger.core.dto.NextStepFormat;
import com.anyview.gdb.utils.debugger.core.dto.QuitDebugFormat;
import com.anyview.gdb.utils.debugger.core.dto.lab.DebugInfo;

/**
 * @author ojj
 */
public interface LabDebugService {
    /**
     * 执行开始调试
     * @param debugInfo 调试信息
     * @return 统一返回
     */
    ResultDto<?> executeStartDebug(DebugInfo debugInfo);

    /**
     * 执行调试下一步
     * @param nextStepFormat nextStepFormat
     * @return 统一返回
     */
    ResultDto<?> executeNextStep(NextStepFormat nextStepFormat);

    /**
     * 执行退出调试
     * @param quitDebugFormat 退出调试信息
     * @return 统一返回
     */
    ResultDto<?> executeQuitDebug(QuitDebugFormat quitDebugFormat);

    /**
     * 执行改变断电
     * @param breakPointOrWatchpointFormat 断电或观察点信息
     * @return 统一返回
     */
    ResultDto<?> executeChangeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat);

    /**
     * 执行获取展开变量信息
     * @param name 名称
     * @return 统一返回
     */
    ResultDto<?> executeGetFollowVariate(String name);

    /**
     * 执行设置观察点
     * @param breakPointOrWatchpointFormat 断点或观察点信息
     * @return 统一返回
     */
    ResultDto<?> executeSetWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat);

}
