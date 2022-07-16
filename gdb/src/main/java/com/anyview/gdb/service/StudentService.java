package com.anyview.gdb.service;

import com.anyview.entity.Student;

public interface StudentService {




    //登出
    void updateLoginState(Long studentId);

    Student getStudentById(Long id);



    void setLogin(Long sid);
}
