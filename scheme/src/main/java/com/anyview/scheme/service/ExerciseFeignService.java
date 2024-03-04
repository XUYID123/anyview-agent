package com.anyview.scheme.service;

import com.anyview.dto.ResultDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 使用openFeign调用exercise-service的接口
 * @author cjm
 * @date 2024-02-23 16:00
 */
@Component
@FeignClient(value = "exercise-service")
public interface ExerciseFeignService {

    @GetMapping("/exerciseVersion/getExerciseVersionList")
    ResultDto getExerciseVersionList(@RequestParam(value = "cid" ,required = false) Integer cid,
                                     @RequestParam(value = "pid" ,required = false) Integer pid,
                                     @RequestParam(value = "vid" ,required = false) Integer vid,
                                     @RequestParam(value = "sid" ,required = false) Integer sid);
}
