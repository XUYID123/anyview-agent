package com.anyview.websocket.service;

import com.anyview.dto.StudentExercise;
import com.anyview.entity.Student;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/6
 */
public interface StudentService extends BaseService<Long, Student> {

    /**
     * 通过学生id查询该生当前学期所在班级的班级id
     * @param sId 学生id
     * @return
     */
    List<Long> findCurrentClassBySid(Long sId);

}
