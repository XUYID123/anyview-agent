package com.anyview.gdb.service;

import com.anyview.gdb.utils.debugger.core.dto.*;
import com.anyview.dto.ResultDto;

import javax.xml.transform.TransformerConfigurationException;


public interface DebugService {

    /**
     * 更新可视化数据列表
     */
    void updateVisualData();

    /**
     * 执行开始调试
     * @param debugFormat 调试信息
     * @return 统一返回
     */
    ResultDto<?> executeStartDebug(DebugFormat debugFormat);

    /**
     * 执行调试下一步
     * @param nextStepFormat nextStepFormat
     * @return 统一返回
     */
    ResultDto<?> executeNextStep(NextStepFormat nextStepFormat);

    /**
     * 重新开启调试
     * @param restartFormat
     * @return 统一返回
     */
    ResultDto<?> executeRestartDebug(RestartFormat restartFormat);

    /**
     * 跳出当前函数
     * @param skipOutFormat skipOutFormat
     * @return 统一返回
     */
    ResultDto<?> executeSkipOut(SkipOutFormat skipOutFormat);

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
