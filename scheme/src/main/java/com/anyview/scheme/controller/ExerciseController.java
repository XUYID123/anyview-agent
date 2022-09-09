package com.anyview.scheme.controller;

import com.anyview.dto.ResultDto;
import com.anyview.scheme.service.UserFeignService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * @author jingshanccc
 * @date 2019-07-21 16:51
 */
@Slf4j
@RestController
@RequestMapping("/exercise")
public class ExerciseController {

    @Resource
    private UserFeignService userFeignService;

    /**
     * 获取任务报告
     * @return 当前任务报告
     */
    @GetMapping("/report")
    public ResultDto<?> getReport() {
        return userFeignService.getReport();
    }

}
