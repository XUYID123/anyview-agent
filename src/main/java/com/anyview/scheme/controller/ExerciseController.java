package com.anyview.scheme.controller;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Exercise;
import com.anyview.scheme.service.ExerciseService;
import com.anyview.scheme.service.UserFeignService;
import com.anyview.utils.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-07-21 16:51
 */
@Slf4j
@RestController
@RequestMapping("/exercise")
public class ExerciseController {

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private UserFeignService userFeignService;

    /**
     * 获取任务报告
     * @return
     */
    @GetMapping("/report")
    public ResultDto<?> getReport() {
        return userFeignService.getReport();
    }

}
