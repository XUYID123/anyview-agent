package com.anyview.exercise.controller;

import com.anyview.dto.AnyviewRole;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.exercise.service.LabExerciseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author Makonike
 * @date 2022-08-06 12:48
 **/
@RestController("/ExerciseCorrect/lab")
public class LabExerciseCorrectController {

    @Resource
    private LabExerciseService labExerciseService;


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
                                                @RequestParam(value = "search") String search,
                                                @RequestParam(value = "sortPropertyName") String sortPropertyName,
                                                @RequestParam(value = "sortRule") String sortRule,
                                                @RequestParam(value = "pageNumber") Integer pageNumber,
                                                @RequestParam(value = "pageSize") Integer pageSize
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
     * @param schemeId         作业表id
     * @param classIds         班级id
     * @param search           模糊查询：班级、学号、姓名
     */
    @GetMapping("/list/homework/student-data")
    public ResultDto<?> studentDataListOfHomework(Long teacherId,
                                                  @RequestParam String term,
                                                  Long courseId,
                                                  @RequestParam Long schemeId,
                                                  @RequestParam Long[] classIds,
                                                  String search,
                                                  String sortPropertyName,
                                                  String sortRule,
                                                  Integer pageNumber,
                                                  Integer pageSize
    ) {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        List<Long> classIdList = new ArrayList<>(classIds.length);
        Collections.addAll(classIdList, classIds);
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        teacherId = role.isTeacher() ? currentUser.getId() : teacherId;
        return ResultDto.buildSuccessData(labExerciseService.getStudentDataList(teacherId, term, courseId, schemeId, classIdList, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }



}
