package com.anyview.user.init;

import com.anyview.entity.Student;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.utils.ApplicationHelper;

import java.util.Collections;
import java.util.stream.Collectors;

/**
 * @author hjq
 * @date 2023/11/28 23:56
 */
public abstract class ScoreInit implements Runnable {

    @Override
    public void run() {

    }

    protected void reloadOneStudentScore(Long studentId){

    }

    protected void reloadOneClassScore(Long classId){

    }
}
