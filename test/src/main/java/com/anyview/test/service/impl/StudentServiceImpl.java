package com.anyview.test.service.impl;

import com.anyview.test.entity.StudentTable;
import com.anyview.test.mapper.StudentMapper;
import com.anyview.test.service.StudentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * @author 23217
 */
@Service
public class StudentServiceImpl extends ServiceImpl<StudentMapper, StudentTable> implements StudentService{
    @Autowired
    private StudentMapper studentMapper;


    @Override
    public List<StudentTable> findByClassId(Long classId) {
        return studentMapper.findByClassId(classId);
    }
}
