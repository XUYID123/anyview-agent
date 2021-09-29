package com.anyview.gdb.service.impl;

import com.anyview.dao.StudentDao;
import com.anyview.entity.Student;
import com.anyview.gdb.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-02-08 11:36
 */
@Service
public class StudentServiceImpl implements StudentService {

    //private final StudentRepository studentRepository;
    //private final SystemUserConfig userConfig;
    //private final MailService mailService;
    //private final ExerciseRepository exerciseRepository;
    //private final ClassAndStudentRepository classAndStudentRepository;


    private final StudentDao studentDao;

    @Autowired
    public StudentServiceImpl(/*StudentRepository studentRepository, ExerciseRepository exerciseRepository, ClassAndStudentRepository classAndStudentRepository, */StudentDao studentDao) {
/*        this.studentRepository = studentRepository;
        //this.userConfig = userConfig;
        //this.mailService = mailService;
        this.exerciseRepository = exerciseRepository;
        this.classAndStudentRepository = classAndStudentRepository;*/
        this.studentDao = studentDao;
    }




    @Override
    public void updateLoginState(Long studentId) {
        studentDao.updateStudentLoginState(studentId);
    }

    @Override
    public Student getStudentById(Long id) {
        return studentDao.getStudentById(id);
    }


    @Override
    public void setLogin(long sid) {
        studentDao.setLogin(sid);
    }





}
