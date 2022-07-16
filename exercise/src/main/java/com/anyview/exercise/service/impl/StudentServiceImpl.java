package com.anyview.exercise.service.impl;

import com.anyview.dao.StudentDao;
import com.anyview.entity.Student;
import com.anyview.exercise.service.StudentService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;

@Service
public class StudentServiceImpl extends BaseServiceImpl<Long, Student> implements StudentService {
    @Autowired
    private StudentDao studentDao;
    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = studentDao;
    }

    @Override
    public Student simpleFind(Long sid) {
        return studentDao.getStudentById(sid);
    }

    @Override
    public List<Student> findListByClassId(Long classId) {
        List<Student> students = studentDao.findByClassId(classId);
        return students;
    }
}
