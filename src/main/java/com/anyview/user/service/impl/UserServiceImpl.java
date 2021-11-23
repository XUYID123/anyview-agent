package com.anyview.user.service.impl;

import com.anyview.dto.User;
import com.anyview.user.service.StudentService;
import com.anyview.user.service.TeacherService;
import com.anyview.user.service.UserService;
import com.anyview.user.utils.ApplicationHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

import static com.anyview.user.utils.RedisUtil.setLoginStatus;

/**
 * @author dada
 * @date 2021/4/9-11:51
 */
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private StudentService studentService;

    @Resource
    private TeacherService teacherService;

    @Override
    public void logout() {
        User user = ApplicationHelper.getCurrentUserEntity();

        // 设置为下线(超级管理员就没有必要整redis的了)
        if(!user.isSuperManager()){
            setLoginStatus(user, false);
        }
    }

    @Override
    public String getEmailIfAbsent(User user) {
        String email = null;
        if(user.isStudent()){
            email = studentService.find(user.getId()).getEmail();
        }
        if(user.isTeacher()){
            email = teacherService.find(user.getId()).getEmail();
        }
        return email;
    }
}
