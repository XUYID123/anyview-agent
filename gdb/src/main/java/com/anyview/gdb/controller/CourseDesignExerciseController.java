package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.dto.CourseDesignCodeInfo;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.CourseDesignExerciseService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfoNew;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * @author 王子晴
 * @create 2023-10-23-17:12
 * 课程设计的exerciseController
 */
@Slf4j
@RestController
@RequestMapping("/exercise/courseDesign")
public class CourseDesignExerciseController {

    @Resource
    private CourseDesignExerciseService courseDesignExerciseService;

    /**
     * 学生练习保存代码
     * @param courseDesignExerciseCodeInfo 做题数据id与代码信息
     * @return ResultDto<JSONObject>
     */
    @PostMapping("/saveCode")
    @XdbControllerLog(description = "用户请求保存代码操作")
    public ResultDto<?> saveCode(@RequestBody CourseDesignCodeInfo courseDesignExerciseCodeInfo) {
        return courseDesignExerciseService.saveCode(courseDesignExerciseCodeInfo.getCourseDesignExerciseId(),
                courseDesignExerciseCodeInfo.getCodeInfo(),
                GdbApplicationHelper.getCurrentUserInfo().isTeacher()
        );
    }

    /**
     * 获取练习的代码
     * @param courseDesignExerciseId 练习id
     * @return ResultDto
     */
    @GetMapping("/getCode")
    @XdbControllerLog(description = "用户请求获取已通过代码操作")
    public ResultDto<?> getCode(Long courseDesignExerciseId) {
        return courseDesignExerciseService.getCode(courseDesignExerciseId);
    }

    /**
     * 删除用户自己创建的文件
     * @param
     * @return
     */
    @PostMapping("/delFile")
    @XdbControllerLog(description = "用户请求删除已创建的文件操作")
    public ResultDto<?> deleteFile(@RequestBody CourseDesignCodeInfo courseDesignExerciseCodeInfo) {
        return courseDesignExerciseService.delFileCreatedByStu(courseDesignExerciseCodeInfo);
    }



}
