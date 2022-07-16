package com.anyview.exam.service;

import com.anyview.dto.ClassSelectDto;
import com.anyview.entity.ClassEntity;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/9
 */
public interface ClassService extends BaseService<Long, ClassEntity> {

    List<ClassEntity> findTeachClassByTeacherId(Long teacherId);

    List<ClassEntity> findClassByManagerId(Long managerId);

    List<ClassEntity> findByExamPlanId(Long epId);

    List<ClassEntity> findByStudentId(Long studentId);

    /**
     * 根据教师id和课程id 查询可选班级
     * @param courseId 课程id
     * @return 可选班级
     */
    List<ClassSelectDto> getSelect(Long courseId, String term);


    /**
     * 获取练习关联的班级
     * @param practiceId 练习id
     * @return 班级id+name集合
     */
    List<ClassSelectDto> getByPracticeId(Long practiceId);
}
