package com.anyview.exam.service;

import com.anyview.dto.StudentExercise;
import com.anyview.entity.Student;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/6
 */
public interface StudentService extends BaseService<Long, Student> {

    List<Student> findByClassId(Long classId);

    List<Long> findClassBySid(Long sId);

    List<StudentExercise> findStudentExercisesByClassId(Long classId, Long VID);

    String getIpAddressById(Long id);
}
