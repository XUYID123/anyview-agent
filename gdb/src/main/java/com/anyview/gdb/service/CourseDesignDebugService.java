package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.utils.debugger.core.dto.codeData.WatchPointInfo;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.DebugInfoCourseDesign;
import com.anyview.gdb.utils.debugger.core.dto.lab.*;

/**
 * @author 王子晴
 * @create 2023-10-23-13:03
 */
public interface CourseDesignDebugService {

    /**
     * 更新可视化数据列表
     */
    void updateVisualData();

    /**
     * 执行开始调试
     * @param debugInfo 调试信息
     * @return 统一返回
     */
    ResultDto<?> executeStartDebug(DebugInfoCourseDesign debugInfo);

    /**
     * 执行调试下一步
     * @param nextStepInfo nextStepFormat
     * @return 统一返回
     */
    ResultDto<?> executeNextStep(NextStepInfo nextStepInfo);

    /**
     * 跳出当前函数
     * @param skipOutInfo skipOutInfo
     * @return 统一返回
     */
    ResultDto<?> executeSkipOut(SkipOutInfo skipOutInfo);

    /**
     * 重新开启调试
     *
     * @param restartInfo
     * @return 统一返回
     */
    ResultDto<?> executeRestartDebug(RestartInfo restartInfo);

    /**
     * 执行退出调试
     * @param quitDebugInfo 退出调试信息
     * @return 统一返回
     */
    ResultDto<?> executeQuitDebug(QuitDebugInfo quitDebugInfo);

    /**
     * 执行改变断点
     * @param breakPointInfo 断点或观察点信息
     * @return 统一返回
     */
    ResultDto<?> executeChangeBreakPoint(BreakPointInfo breakPointInfo);

    /**
     * 获取断点
     * @param courseDesignExerciseId courseDesignExerciseId
     * @return 统一返回 断点信息
     */
    ResultDto<?> getBreakpoints(Long courseDesignExerciseId);

    /**
     * 执行获取展开变量信息
     * @param name 名称
     * @return 统一返回
     */
    ResultDto<?> executeGetFollowVariate(String name);

    /**
     * 执行设置观察点
     * @param watchPointInfo 观察点信息
     * @return 统一返回
     */
    ResultDto<?> executeSetWatchPoint(WatchPointInfo watchPointInfo);


}
