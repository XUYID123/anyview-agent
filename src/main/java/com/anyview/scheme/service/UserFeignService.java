package com.anyview.scheme.service;

import com.anyview.dto.ResultDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 使用openFeign调用user-service的接口
 * @author cjf
 * @date 2021/3/27
 */
@Component
@FeignClient(value = "user-service")
public interface UserFeignService {
    /**
     * 异步更新班级的做题数据
     * @param classId 班级id
     * @param type    更新题目表类型
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/class/{classId}")
    ResultDto<?> reloadClassExercise(@PathVariable Long classId, @RequestParam(value = "type", required = false, defaultValue = "1") Integer type);

    /**
     * 异步更新学生的做题数据
     * @param studentId 学生id
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/student/{studentId}")
    ResultDto<?> reloadStudentExercise(@PathVariable Long studentId);

    /***
     * 获取更新做题数据的进度
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/report")
    ResultDto<?> getReport();
}
