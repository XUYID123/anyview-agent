package com.anyview.exercise.controller;

import com.anyview.dto.AnyviewRole;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.CourseDesignScore;
import com.anyview.exercise.dto.CourseDesignScoreDto;
import com.anyview.exercise.service.CourseDesignFileService;
import com.anyview.exercise.service.CourseDesignService;
import com.anyview.utils.JwtUtil;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * @author 欧子铭
 * @date 2023年11月22日16时
 * discription 课程设计题批改
 */
@RestController
@RequestMapping("/ExerciseCorrect/CourseDesign")
public class CourseDesignExerciseCorrectController {
    @Resource
    private CourseDesignService courseDesignService;

    @Resource
    private CourseDesignFileService courseDesignFileService;
    /**
     * 指定教师、作业表下，相关班级的每个章节数据总结列表
     *
     * @param term             学期. null: 当前学期, "全部学期": 全部学期, 其他: 指定学期
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param proportion       百分之proportion的学生已完成题数
     * @param search           模糊查询：班级名
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 班级数据总结列表
     */
    @GetMapping("/list/class-data")
    public ResultDto<?> classDataListOfHomework(@RequestParam(value = "teacherId") Long teacherId,
                                                @RequestParam(value = "term") String term,
                                                @RequestParam(value = "courseId") Long courseId,
                                                @RequestParam(value = "schemeId") Long schemeId,
                                                @RequestParam(value = "proportion") Integer proportion,
                                                @RequestParam(value = "search", required = false) String search,
                                                @RequestParam(value = "sortPropertyName", required = false) String sortPropertyName,
                                                @RequestParam(value = "sortRule", required = false) String sortRule,
                                                @RequestParam(value = "pageNumber", required = false) Integer pageNumber,
                                                @RequestParam(value = "pageSize", required = false) Integer pageSize
    ) {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        teacherId = role.isTeacher() ? currentUser.getId() : teacherId;
        return ResultDto.buildSuccessData(courseDesignService.getClassDataList(teacherId, courseId, schemeId, term, proportion, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }




    /**
     * 指定作业表、班级下的学生列表
     *
     * @param schemeId 作业表id
     * @param classIds 班级id
     * @param search   模糊查询：班级、学号、姓名
     */
    @GetMapping("/list/homework/student-data")
    public ResultDto<?> studentDataListOfHomework(@RequestParam(value = "teacherId") Long teacherId,
                                                  @RequestParam(value = "term") String term,
                                                  @RequestParam(value = "courseId") Long courseId,
                                                  @RequestParam(value = "schemeId") Long schemeId,
                                                  @RequestParam(value = "classIds") List<Long> classIds,
                                                  @RequestParam(value = "search", required = false) String search,
                                                  @RequestParam(value = "sortPropertyName", required = false) String sortPropertyName,
                                                  @RequestParam(value = "sortRule", required = false) String sortRule,
                                                  @RequestParam(value = "pageNumber", required = false) Integer pageNumber,
                                                  @RequestParam(value = "pageSize", required = false) Integer pageSize
    ) {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        Collections.addAll(classIds);
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        teacherId = role.isTeacher() ? currentUser.getId() : teacherId;
        return ResultDto.buildSuccessData(courseDesignService.getStudentDataList(teacherId, term, courseId, schemeId, classIds, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    @GetMapping("/student-data")
    public ResultDto<?> studentCourseDesignData(@RequestParam(value = "studentId") Long studentId,
                                                @RequestParam(value = "schemeId") Long schemeId,
                                                @RequestParam(value = "courseDesignQuestionId") Long courseDesignQuestionId)
    {
        return ResultDto.buildSuccessData(courseDesignService.getCourseDesignCorrect(schemeId,studentId,courseDesignQuestionId));
    }

    @PostMapping("/practice/score")
    public ResultDto<?> updateScore(@RequestBody CourseDesignScoreDto courseDesignScore){
        return courseDesignService.updateCourseDesignScore(CurrentUserInfo.get(),courseDesignScore);
    }

    @GetMapping("/getFileInformation")
    public ResultDto<?> getFile(@RequestParam(value = "studentId") Long studentId,
                                @RequestParam(value = "exerciseId") Long exerciseId) {
        return ResultDto.buildSuccessData(courseDesignFileService.getFileInformation(studentId, exerciseId));
    }

    /**
     * 作业表图形概况
     *
     * @param token      请求头
     * @param term       学期
     * @param courseId   课程id
     * @param schemeId   作业表id
     * @param classId    班级id数组
     * @param proportion 百分之几的学生完成
     * @return ResultDto<?>
     */
    @GetMapping("/visualChart/scheme")
    public ResultDto<?> visualSchemeTable(@RequestHeader("token") String token,
                                          Long teacherId,
                                          Long courseId,
                                          @RequestParam String term,
                                          @RequestParam Long schemeId,
                                          @RequestParam Long[] classId,
                                          @RequestParam Integer proportion
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        List<Long> classIds = Arrays.asList(classId);
        return ResultDto.buildSuccessData(courseDesignService.visualScheme(schemeId, classIds, proportion));
    }
}