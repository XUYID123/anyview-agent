package com.anyview.exercise.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.ResultDto;
import com.anyview.exercise.service.CourseArrangeService;
import com.anyview.exercise.service.StatisticsService;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.utils.AnyviewSystemUtil;
import com.anyview.utils.JwtUtil;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 数据统计控制层
 * @author xql
 * @date 2021.5.23
 */
@RestController
@RequestMapping("/statistics")
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    @Autowired
    private CourseArrangeService courseArrangeService;

    /**
     * 重新进行全部的数据统计
     * @param seed 进度查询种子
     * @return
     */
    @PostMapping("/reset")
    public ResultDto<?> resetAll(@RequestHeader("token") String token, @RequestParam(required = false) String seed) {
        if (!isPermissionNotLessThanSchoolManager(token)) {
            return ExerciseHelper.notPermission();
        }
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        if (EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
            statisticsService.statisticsAllSchools(seed);
        }
        if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
            statisticsService.statisticsOneSchool(JwtUtil.getCurrentUser(token).getSchoolId(), seed);
        }
        return ResultDto.buildSuccessResult();
    }

    @GetMapping("/latestTime")
    public ResultDto<?> latestResetTime(@RequestHeader("token") String token) {
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        if (EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
            return ResultDto.buildSuccessData(statisticsService.resetDate(null));
        }
        if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
            return ResultDto.buildSuccessData(statisticsService.resetDate(JwtUtil.getCurrentUser(token).getSchoolId()));
        }
        return ExerciseHelper.notPermission();
    }

    /**
     * 各个学校的数据统计列表
     * @param schoolName 模糊查询: 学校名
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @param sortPropertyName 排序的依据字段名
     * @param sortRule 排序规则：ASC或DESC或null（默认升序ASC）
     * @param pageNumber 分页的页码。null是不分页
     * @param pageSize 分页的每页大小
     * @return 各个学校的数据统计列表
     */
    @GetMapping("/list-school")
    public ResultDto<?> listOfSchoolStatistics(@RequestHeader("token") String token,
                                               String startTerm,
                                               String endTerm,
                                               String schoolName,
                                               String sortPropertyName,
                                               String sortRule,
                                               Integer pageNumber,
                                               Integer pageSize
    ) {
        // 权限判断，仅超管访问此方法
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        if (!EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
            return ExerciseHelper.notPermission();
        }
        if ("".equals(startTerm) || "".equals(endTerm)) {
            startTerm = endTerm = null;
        }
        return ResultDto.buildSuccessData(statisticsService.listOfSchoolStatistics(
                startTerm, endTerm, schoolName, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 学期选择列表
     * @param schoolId
     * @param collegeId
     * @param courseId
     * @param teacherId
     * @param schemeId
     * @return
     */
    @GetMapping("/list-term")
    public ResultDto<?> listOfTerms(@RequestHeader("token") String token, Long schoolId, Long collegeId, Long courseId, Long teacherId, Long schemeId) {
        if (schoolId != null) {
            return ResultDto.buildSuccessData(statisticsService.termsListOfSchool(schoolId));
        }
        if (collegeId != null) {
            return ResultDto.buildSuccessData(statisticsService.termsListOfCollege(collegeId));
        }
        if (courseId != null) {
            return ResultDto.buildSuccessData(statisticsService.termsListOfCourse(courseId));
        }
        if (teacherId != null) {
            return ResultDto.buildSuccessData(statisticsService.termsListOfTeacher(teacherId));
        }
        if (schemeId != null) {
            return ResultDto.buildSuccessData(statisticsService.termsListOfScheme(schemeId));
        }
        return ResultDto.buildSuccessData(statisticsService.termsListOfAllSchool());
    }

    /**
     * 指定学校下, 各个学院的数据统计列表
     * @param schoolId 学校id，超管传参
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @param collegeName 模糊查询，学院名
     * @param sortPropertyName
     * @param sortRule
     * @param pageNumber
     * @param pageSize
     * @return
     */
    @GetMapping("/list-college")
    public ResultDto<?> listOfCollegeStatistics(@RequestHeader("token") String token,
                                                @RequestParam Long schoolId,
                                                @RequestParam String startTerm,
                                                @RequestParam String endTerm,
                                                String collegeName,
                                                String sortPropertyName,
                                                String sortRule,
                                                Integer pageNumber,
                                                Integer pageSize
    ) {
        // 仅超管和校级管理访问
        if (!isPermissionNotLessThanSchoolManager(token)) {
            return ExerciseHelper.notPermission();
        }
        return ResultDto.buildSuccessData(statisticsService.listOfCollegeStatistics(
                schoolId, startTerm, endTerm, collegeName, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    @GetMapping("/list-teacher")
    public ResultDto<?> listOfTeachers(@RequestHeader("token") String token,
                                       @RequestParam Long collegeId,
                                       @RequestParam(required = false) String startTerm,
                                       @RequestParam(required = false) String endTerm
    ) {
        if (!isPermissionNotLessThanSchoolManager(token)) {
            return ExerciseHelper.notPermission();
        }
        return ResultDto.buildSuccessData(statisticsService.listOfTeachers(collegeId, startTerm, endTerm));
    }

    @GetMapping("/list-course")
    public ResultDto<?> listOfCourses(@RequestHeader("token") String token,
                                      @RequestParam Long collegeId,
                                      @RequestParam(required = false) String startTerm,
                                      @RequestParam(required = false) String endTerm
    ) {
        if (!isPermissionNotLessThanSchoolManager(token)) {
            return ExerciseHelper.notPermission();
        }
        return ResultDto.buildSuccessData(statisticsService.listOfCourses(collegeId, startTerm, endTerm));
    }

    @GetMapping("/list-scheme")
    public ResultDto<?> listOfSchemes(@RequestHeader("token") String token,
                                      @RequestParam Long collegeId,
                                      @RequestParam(required = false) String startTerm,
                                      @RequestParam(required = false) String endTerm
    ) {
        if (!isPermissionNotLessThanSchoolManager(token)) {
            return ExerciseHelper.notPermission();
        }
        return ResultDto.buildSuccessData(statisticsService.listOfSchemes(collegeId, startTerm, endTerm));
    }

    /**
     * 指定教师的作业表数据统计列表
     * @param teacherId 教师id
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @param search 模糊查询: 课程名, 作业表名, 班级名
     * @param sortPropertyName
     * @param sortRule
     * @param pageNumber
     * @param pageSize
     * @return
     */
    @GetMapping("/list-scheme-teacher")
    public ResultDto<?> listOfSchemeCourseArrangeStatisticsByTeacherId(@RequestHeader("token") String token,
                                                                       @RequestParam Long teacherId,
                                                                       @RequestParam String startTerm,
                                                                       @RequestParam String endTerm,
                                                                       String search,
                                                                       String sortPropertyName,
                                                                       String sortRule,
                                                                       Integer pageNumber,
                                                                       Integer pageSize
    ) {
        // 仅超管和校级管理访问
        if (!isPermissionNotLessThanSchoolManager(token)) {
            return ExerciseHelper.notPermission();
        }
        if (null == startTerm || startTerm.length() <= 0 || null == endTerm || endTerm.length() <= 0) {
            startTerm = endTerm = AnyviewSystemUtil.getThisTerm();
        }
        return ResultDto.buildSuccessData(statisticsService.listOfSchemeCourseArrangeStatisticsByTeacherId(teacherId,
                startTerm, endTerm, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 指定课程下的作业表数据列表
     * @param courseId 课程id
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @param search 模糊查询: 作业表名, 班级名
     * @param sortPropertyName
     * @param sortRule
     * @param pageNumber
     * @param pageSize
     * @return
     */
    @GetMapping("/list-scheme-course")
    public ResultDto<?> listOfSchemeCourseArrangeStatisticsByCourseId(@RequestHeader("token") String token,
                                                                      @RequestParam Long courseId,
                                                                      @RequestParam String startTerm,
                                                                      @RequestParam String endTerm,
                                                                      String search,
                                                                      String sortPropertyName,
                                                                      String sortRule,
                                                                      Integer pageNumber,
                                                                      Integer pageSize
    ) {
        // 仅超管和校级管理访问
        if (!isPermissionNotLessThanSchoolManager(token)) {
            return ExerciseHelper.notPermission();
        }
        if (null == startTerm || startTerm.length() <= 0 || null == endTerm || endTerm.length() <= 0) {
            startTerm = endTerm = AnyviewSystemUtil.getThisTerm();
        }
        return ResultDto.buildSuccessData(statisticsService.listOfSchemeCourseArrangeStatisticsByCourseId(courseId,
                startTerm, endTerm, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 列表, 指定作业表下的相关班级数据
     * @param schemeId 作业表id
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @param search 模糊查询: 班级名, 课程名
     * @param sortPropertyName
     * @param sortRule
     * @param pageNumber
     * @param pageSize
     * @return
     */
    @GetMapping("/list-class")
    public ResultDto<?> listOfSchemeCourseArrangeStatisticsBySchemeId(@RequestHeader("token") String token,
                                                                      @RequestParam Long schemeId,
                                                                      @RequestParam String startTerm,
                                                                      @RequestParam String endTerm,
                                                                      String search,
                                                                      String sortPropertyName,
                                                                      String sortRule,
                                                                      Integer pageNumber,
                                                                      Integer pageSize
    ) {
        // 仅超管和校级管理访问
        if (!isPermissionNotLessThanSchoolManager(token)) {
            return ExerciseHelper.notPermission();
        }
        if (null == startTerm || startTerm.length() <= 0 || null == endTerm || endTerm.length() <= 0) {
            startTerm = endTerm = AnyviewSystemUtil.getThisTerm();
        }
        return ResultDto.buildSuccessData(statisticsService.listOfSchemeCourseArrangeStatisticsBySchemeId(schemeId,
                startTerm, endTerm, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    private boolean isPermissionNotLessThanTeacher(String token) {
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        return !EnumConstants.authorityEnum.student.getValue().equals(roleId);
    }

    private boolean isPermissionNotLessThanSchoolManager(String token) {
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        boolean isSchool = EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId);
        boolean isSuper = EnumConstants.authorityEnum.superManager.getValue().equals(roleId);
        return isSchool || isSuper;
    }

}
