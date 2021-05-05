package com.anyview.gdb.service;

import com.anyview.entity.Student;


import java.util.List;

public interface StudentService {




    //登出
    void updateLoginState(Long studentId);



    void setLogin(int sid);
}
