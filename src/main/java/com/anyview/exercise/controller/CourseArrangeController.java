package com.anyview.exercise.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Course;
import com.anyview.entity.CourseArrange;
import com.anyview.exercise.service.CourseArrangeService;
import com.anyview.exercise.service.CourseService;
import com.anyview.exercise.utils.SortComparator;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/courseArrange")
public class CourseArrangeController {

    @Autowired
    private CourseArrangeService courseArrangeService;

    @Autowired
    private CourseService courseService;

    /**
     * 获取可选学期列表
     * @param token 请求头
     * @param schoolId 学校id
     * @return 可选学期列表，当前和历史
     */
    @GetMapping("/list-term")
    public ResultDto<?> termList(@RequestHeader("token") String token, Long schoolId) {
        UserInfo userInfo = JwtUtil.getCurrentUser(token);
        Long roleId = userInfo.getRoleId();
        // 权限判断
        boolean judge = EnumConstants.authorityEnum.superManager.getValue().equals(roleId) ||
                EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId) ||
                EnumConstants.authorityEnum.teacher.getValue().equals(roleId);
        if (!judge) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
        }
        return ResultDto.buildSuccessData(courseArrangeService.termList(userInfo,schoolId));
    }

    /**
     * 获取课程编排  --超管/管理员
     * @param token
     * @param schoolId
     * @param term
     * @return
     */
    @GetMapping("/list-course")
    public ResultDto<?> courseList(@RequestHeader("token") String token, Long schoolId, String term) {
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        HashMap<String, Object> map = new HashMap<>();
        // 权限判断
        if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
            schoolId = JwtUtil.getCurrentUser(token).getSchoolId();
        } else if (!EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
        }
        map.put("UnID",schoolId);
        map.put("Term",term);
        List<CourseArrange> courseArranges = courseArrangeService.findListBySchoolIdAndTerm(map);
        // 抽取到course
        LinkedList<Course> courses = new LinkedList<>();
        courseArranges.forEach(courseArrange -> {
            Course course = new Course();
            course.setId(courseArrange.getCourseId());
            course.setName(courseArrange.getCourseName());
            courses.add(course);
        });
        courses.sort(new SortComparator(CourseArrange.class,"name","asc","name"));
        return ResultDto.buildSuccessData(courses);
    }

}
