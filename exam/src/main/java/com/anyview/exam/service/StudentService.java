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

    /**
     * 通过学生id查询所有的班级id
     * @param sId 学生id
     * @return
     */
    List<Long> findClassBySid(Long sId);

    /**
     * 通过学生id查询该生当前学期所在班级的班级id
     * @param sId 学生id
     * @return
     */
    List<Long> findCurrentClassBySid(Long sId);

    List<StudentExercise> findStudentExercisesByClassId(Long classId, Long VID);
}
