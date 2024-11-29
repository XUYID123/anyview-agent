package com.anyview.test.service;

import com.anyview.test.entity.Student;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * @author 23217
 */
public interface StudentService extends IService<Student> {
    List<Student> findByClassId(Long classId);
}
