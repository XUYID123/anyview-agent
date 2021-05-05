package com.anyview.exam.service;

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
}
