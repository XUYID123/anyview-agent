package com.anyview.exercise.service;

import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.Student;
import com.anyview.service.BaseService;

import java.util.List;

public interface ClassAndStudentService extends BaseService<Long, ClassAndStudent> {

    String PARAM_CLASS_ID = "cid";

    // xql: 根据班级id查有多少学生
    int howManyStudents(Long cid);

    List<Student> findStudentsByCid(Long classId);

    /**
     * 根据班级id获取所有学生的sid
     * @param classId 班级id
     * @return
     */
    List<ClassAndStudent> getsIdsBycId(Long classId);

    /**
     * 学生数
     * @param classId 班级id
     * @return
     */
    int getStudentCountInClass(Long classId);
}
