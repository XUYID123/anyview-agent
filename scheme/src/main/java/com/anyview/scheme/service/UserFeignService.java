package com.anyview.scheme.service;

import com.anyview.dto.ResultDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 使用openFeign调用user-service的接口
 * @author cjf & Makonike
 * @date 2021/3/27
 */
@Component
@FeignClient(value = "user-service")
public interface UserFeignService {
    /**
     * 异步更新班级的做题数据
     * @param classId 班级id
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/class/{classId}")
    ResultDto<?> reloadClassExercise(@PathVariable Long classId);

    /**
     * 异步更新班级的exercise做题数据
     * @param classId 班级id
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/code/class/{classId}")
    ResultDto<?> reloadClassCodeExercise(@PathVariable Long classId);

    /**
     * 异步更新班级的实验题做题数据
     * @param classId 班级id
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/lab/class/{classId}")
    ResultDto<?> reloadClassLabExercise(@PathVariable Long classId);

    /**
     * 异步更新班级的课程设计题做题数据
     * @param classId 班级id
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/course/class/{classId}")
    ResultDto<?> reloadClassCourseExercise(@PathVariable Long classId);

    /**
     * 异步更新学生的做题数据
     * @param studentId 学生id
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/student/{studentId}")
    ResultDto<?> reloadStudentExercise(@PathVariable Long studentId);

    /**
     * 异步更新学生的做题数据
     * @param studentId 学生id
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/code/student/{studentId}")
    ResultDto<?> reloadStudentCodeExercise(@PathVariable Long studentId);

    /**
     * 异步更新学生的实验题做题数据
     * @param studentId 学生id
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/lab/student/{studentId}")
    ResultDto<?> reloadStudentLabExercise(@PathVariable Long studentId);

    /**
     * 异步更新学生的课程设计题做题数据
     * @param studentId 学生id
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/course/student/{studentId}")
    ResultDto<?> reloadStudentCourseExercise(@PathVariable Long studentId);

    /***
     * 获取更新做题数据的进度
     * @return 更新做题数据的进度
     */
    @RequestMapping("/exercise/report")
    ResultDto<?> getReport();

    /**
     * 根据学生id初始化scoreTable
     * @param studentId 学生id
     * @return 报告
     */
    @RequestMapping("/scoreTable/student/{studentId}")
    ResultDto<?> reloadStudentScoreTable(@PathVariable Long studentId);

    /**
     * 根据班级id初始化scoreTable
     * @param classId 班级id
     * @return 报告
     */
    @RequestMapping("/scoreTable/class/{classId}")
    ResultDto<?> reloadClassScoreTable(@PathVariable Long classId);
}
