package com.anyview.exam.service.Impl;

import com.anyview.dao.StudentDao;
import com.anyview.dto.StudentExercise;
import com.anyview.entity.Student;
import com.anyview.exam.service.StudentService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/6
 */
@Service
public class StudentServiceImpl extends BaseServiceImpl<Long, Student> implements StudentService {

    @Autowired
    private StudentDao studentDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = studentDao;
    }

    @Override
    public void updateLoginStatusByExampleId(Long epId) {
        HashMap<String, Object> params = new HashMap<>(1);
        params.put("epId", epId);
        studentDao.updateLoginStatus(params);
    }

    @Override
    public List<Student> findByClassId(Long classId) {
        return studentDao.findByClassId(classId);
    }

    @Override
    public List<Long> findClassBySid(Long sId) {
        return studentDao.findClassBySid(sId);
    }

    @Override
    public void updateLoginStatus(Long sid, Integer loginStatus) {
        HashMap<String, Object> params = new HashMap<>(2);
        params.put("sId", sid);
        params.put("loginStatus", loginStatus);
        studentDao.updateLoginStatus(params);
    }

    @Override
    public List<StudentExercise> findStudentExercisesByClassId(Long epId) {
        return studentDao.findStudentExercisesByClassId(epId);
    }
}
