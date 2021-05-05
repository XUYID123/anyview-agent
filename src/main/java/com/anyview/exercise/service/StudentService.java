package com.anyview.exercise.service;

import com.anyview.entity.Student;
import com.anyview.service.BaseService;

public interface StudentService extends BaseService<Long, Student> {
    Student simpleFind(Long sid);
}
