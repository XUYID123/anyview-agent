package com.anyview.test.service;

import com.anyview.test.entity.StudentTable;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * @author 23217
 */
public interface StudentService extends IService<StudentTable> {
    List<StudentTable> findByClassId(Long classId);
}
