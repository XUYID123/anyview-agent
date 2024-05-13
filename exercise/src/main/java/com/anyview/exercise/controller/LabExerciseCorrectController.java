package com.anyview.exercise.controller;

import com.anyview.dto.*;
import com.anyview.exercise.dto.LabExerciseDetail;
import com.anyview.exercise.service.CourseArrangeService;
import com.anyview.exercise.service.LabExerciseService;
import com.anyview.exercise.service.LabQuestionService;
import com.anyview.utils.JwtUtil;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 实验题批改
 * @author Makonike
 * @date 2022-08-06 12:48
 **/
@RestController
@RequestMapping("/ExerciseCorrect/lab")
public class LabExerciseCorrectController {

    @Resource
    private LabExerciseService labExerciseService;

    @Resource
    private CourseArrangeService courseArrangeService;

    @Resource
    private LabQuestionService labQuestionService;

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
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        teacherId = role.isTeacher() ? currentUser.getId() : teacherId;
        return ResultDto.buildSuccessData(labExerciseService.getClassDataList(teacherId, courseId, schemeId, term, proportion, search, sortPropertyName, sortRule, pageNumber, pageSize));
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
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        Collections.addAll(classIds);
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        teacherId = role.isTeacher() ? currentUser.getId() : teacherId;
        return ResultDto.buildSuccessData(labExerciseService.getStudentDataList(teacherId, term, courseId, schemeId, classIds, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 根据教师id和作业表id, 获取作业表的全部题目数据.
     * 数据包括教师的作业表下, 其相关班级学生的做题结果总结:
     * 已完成人数, 平均编译正确/错误次数, 平均运行正确/错误次数, 平均做题时长
     *
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param term             学期
     * @param search           模糊查询: 题目编号, 题目简介
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 题目数据总结列表
     */
    @GetMapping("/list/problem-data")
    public ResultDto<?> problemDataListOfHomework(@RequestParam(value = "teacherId") Long teacherId,   // 管理传参
                                                  @RequestParam(value = "courseId") Long courseId,    // 教师必传
                                                  @RequestParam(value = "schemeId") Long schemeId,
                                                  @RequestParam(value = "term") String term,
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
        // 教师权限
        if (role.isTeacher()) {
            return ResultDto.buildSuccessData(labExerciseService.getQuestionDataListForTeacher(currentUser.getId(), courseId, schemeId, term, search, sortPropertyName, sortRule, pageNumber, pageSize));
        }
        // 管理员权限
        if (role.isManager()) {
            return ResultDto.buildSuccessData(labExerciseService.getQuestionDataListForTeacher(teacherId, courseId, schemeId, term, search, sortPropertyName, sortRule, pageNumber, pageSize));
        }
        // 学生权限
        Long classId = courseArrangeService.findCidByStuCourseArrange(term, courseId, schemeId, currentUser.getId());
        return ResultDto.buildSuccessData(labExerciseService.getQuestionDataListForStudent(null, term, courseId, schemeId, classId, currentUser.getId(), search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 指定教师, 作业表, 相关班级里学生在这道题的做题数据总结
     *
     * @param teacherId 教师id
     * @param courseId  课程id
     * @param schemeId  作业表id
     * @param term      学期
     * @param problemId 题目id
     * @return 全部/已完成的学生的平均编译正确/错误次数, 平均运行正确/错误次数, 平均做题时长
     */
    @GetMapping("/problem-data")
    public ResultDto<?> problemDataAvg(@RequestParam(value = "teacherId") Long teacherId,
                                       @RequestParam(value = "courseId") Long courseId,
                                       @RequestParam(value = "schemeId") Long schemeId,
                                       @RequestParam(value = "term") String term,
                                       @RequestParam(value = "problemId") Long problemId
    ) {
        UserInfo currentUser = CurrentUserInfo.get();
        // 教师权限
        if (currentUser.isTeacher()) {
            return ResultDto.buildSuccessData(labExerciseService.problemDataAvg(currentUser.getId(), courseId, schemeId, term, problemId, null));
        }
        // 管理权限
        if (currentUser.isManager()) {
            return ResultDto.buildSuccessData(labExerciseService.problemDataAvg(teacherId, courseId, schemeId, term, problemId, null));
        }
        // 学生权限
        Long classId = courseArrangeService.findCidByStuCourseArrange(term, courseId, schemeId, currentUser.getId());
        return ResultDto.buildSuccessData(labExerciseService.problemDataAvg(null, courseId, schemeId, term, problemId, classId));
    }

    /**
     * 获取题目
     * 现在只包括: 题目内容
     *
     * @param problemId 题目id
     * @return 题目（只包含部分属性）
     */
    @GetMapping("/problem")
    public ResultDto<?> getProblem(@RequestParam("problemId") Long problemId) {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        return ResultDto.buildSuccessData(labQuestionService.simpleFindByProblemId(problemId));
    }

    /**
     * 指定教师、作业表、题目、班级下，学生的做题数据列表
     *
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param problemId        题目id
     * @param classId          班级id
     * @param term             学期. null: 当前学期, "全部学期": 全部学期, 其他: 指定学期
     * @param search           模糊查询：班级名，学号，姓名
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 学生做题数据列表
     */
    @GetMapping("/list/problem/student-data")
    public ResultDto<?> getStudentDataListForProblem(@RequestParam(value = "teacherId") Long teacherId,
                                                     @RequestParam(value = "courseId") Long courseId,
                                                     @RequestParam(value = "schemeId") Long schemeId,
                                                     @RequestParam(value = "problemId") Long problemId,
                                                     @RequestParam(value = "term") String term,
                                                     @RequestParam(value = "classId") Long classId,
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
        // 教师权限
        if (role.isTeacher()) {
            return ResultDto.buildSuccessData(labExerciseService.getStudentDataListForQuestion(currentUser.getId(), courseId, schemeId, problemId, classId, term, search, sortPropertyName, sortRule, pageNumber, pageSize));
        }
        // 管理权限
        if (role.isManager()) {
            AnyviewPageInfo<LabExerciseDetail> pageInfo = labExerciseService.getStudentDataListForQuestion(teacherId, courseId, schemeId, problemId, classId, term, search, sortPropertyName, sortRule, pageNumber, pageSize);
            for (LabExerciseDetail exerciseDetail : pageInfo.getList()) {
                // 不可修改
                exerciseDetail.setProcessReadOnly(0);
                exerciseDetail.setQualityReadOnly(0);
            }
            return ResultDto.buildSuccessData(pageInfo);
        }
        throw new RuntimeException("权限不足");
    }


    /**
     * 指定教师、作业表、题目、班级下，学生的练习题批改数据上下文信息
     *
     * @param labQuestionId 实验题题目id
     * @param classId       班级id
     * @return 学生练习题批改数据上下文信息
     */
    @GetMapping("/list/practice/info")
    public ResultDto<?> getStudentDataListForPracticeInfo(@RequestParam(value = "labQuestionId") Long labQuestionId,
                                                          @RequestParam(value = "classId") Long classId
    ) {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        // 教师权限
        if (role.isTeacher() || role.isManager()) {
            return ResultDto.buildSuccessData(labExerciseService.getLabPracticeCorrectInfo(labQuestionId, classId));
        }
        throw new RuntimeException("权限不足");
    }

    /**
     * 指定教师、作业表、题目、班级下，学生的练习题做题数据列表
     *
     * @param studentId     学生id
     * @param labQuestionId 实验题题目id
     * @return 学生做题数据列表
     */
    @GetMapping("/list/practice/student-data")
    public ResultDto<?> getStudentDataListForPractice(@RequestParam(value = "studentId") Long studentId,
                                                      @RequestParam(value = "schemeId") Long schemeId,
                                                      @RequestParam(value = "labQuestionId") Long labQuestionId
    ) {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        // 教师权限
        if (role.isTeacher() || role.isManager()) {
            return ResultDto.buildSuccessData(labExerciseService.getLabPracticeCorrect(currentUser, schemeId, studentId, labQuestionId));
        }
        throw new RuntimeException("权限不足");
    }

    /**
     * 教师为单题赋分
     * @param practiceScoreDto 练习题分数dto
     * @return  resultDto
     */
    @PostMapping("/practice/score")
    public ResultDto<?> updateScore(@RequestBody PracticeScoreDto practiceScoreDto){
        UserInfo userInfo = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(userInfo.getRoleId());
        // 教师权限
        if (role.isTeacher() || role.isManager()) {
            return labExerciseService.updatePracticeScore(userInfo, practiceScoreDto);
        }
        throw new RuntimeException("权限不足");
    }

    /**
     * 实验题作业表图形概况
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
        return ResultDto.buildSuccessData(labExerciseService.visualScheme(schemeId,classIds,proportion));
    }

}
