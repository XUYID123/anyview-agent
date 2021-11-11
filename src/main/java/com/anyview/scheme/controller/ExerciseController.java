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

    //todo:这里的时间搓是前端传递的？
    @PostMapping("/operate")
    public ResultDto<String> updateAccumTime(Long eid, Long accumTime, String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (currentUser.isStudent()){
            String response = null;
            Exercise exercise = exerciseService.find(eid);
            if (exercise == null) {
                response = "试题不存在";
            } else {
                log.info("更新学生【{}】题号为【{}】的做题时间为{}秒",currentUser.getId(),eid,accumTime);
                exercise.setAccumTime(accumTime);
                exerciseService.update(exercise);
                response = "更新"+exercise.getEid()+"做题时间为"+accumTime+"秒";
            }

            return ResultDto.buildSuccessData(ResultCodeEnum.UpdateAccumTimeRes.getCode(), response);
        }
        return ResultDto.buildSimpleErrorMessage("该token无效");
    }
    /**
     * 获取任务报告
     * @return
     */
    @GetMapping("/report")
    public ResultDto<?> getReport() {
        return userFeignService.getReport();
    }

}
