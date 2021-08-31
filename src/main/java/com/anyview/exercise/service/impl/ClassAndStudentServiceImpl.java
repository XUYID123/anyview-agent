package com.anyview.exercise.service.impl;

import com.anyview.dao.ClassAndStudentDao;
import com.anyview.dao.StudentDao;
import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.Student;
import com.anyview.exercise.service.ClassAndStudentService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ClassAndStudentServiceImpl extends BaseServiceImpl<Long, ClassAndStudent> implements ClassAndStudentService {

    @Autowired
    private ClassAndStudentDao classAndStudentDao;

    @Autowired
    private StudentDao studentDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = classAndStudentDao;
    }

    // xql: 根据班级id查有多少学生
    @Override
    public int howManyStudents(Long cid) {
        return classAndStudentDao.howManyStudents(cid);
    }

    @Override
    public List<Student> findStudentsByCid(Long classId) {
        return studentDao.findByClassId(classId);
    }

    @Override
    public List<ClassAndStudent> getsIdsBycId(Long classId) {
        Map<String, Object> params = new HashMap<>();
        params.put("cid",classId);
        return classAndStudentDao.findByParams(params);
    }

    @Override
    public int getStudentCountInClass(Long classId) {
        return classAndStudentDao.howManyStudents(classId);
    }
}
