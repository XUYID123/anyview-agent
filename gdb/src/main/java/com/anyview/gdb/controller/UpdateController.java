package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.aop.annotation.UpdateXdbLastOperateTime;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.CourseDesignDebugService;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.service.LabDebugService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @author navie
 * @create 2024-07-09-17:04
 */
@Slf4j
@RestController
@RequestMapping("/update")
public class UpdateController {

    @Resource
    DebugService debugService;

    @Resource
    LabDebugService labDebugService;

    @Resource
    CourseDesignDebugService courseDesignDebugService;


    /**
     * 更新可视化数据列表
     * @return 更新结果
     */
    @PostMapping("/visualData")
    @XdbControllerLog(description = "用户更新可视化列表")
    @UpdateXdbLastOperateTime
    public ResultDto<?> updateVisualData() {
        try {
            debugService.updateVisualData();
            labDebugService.updateVisualData();
            courseDesignDebugService.updateVisualData();
        } catch (Exception e) {
            // 记录异常信息（可选）
            log.error("更新可视化数据列表时发生异常", e);
            // 创建失败结果对象并返回
            return ResultDto.buildSimpleErrorMessage("更新可视化数据列表失败");
        }
        return ResultDto.buildSuccessResult();
    }
}
