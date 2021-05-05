package com.anyview.exercise.service.impl;

import com.anyview.dao.CollegeDao;
import com.anyview.dao.CourseDao;
import com.anyview.entity.College;
import com.anyview.entity.Course;
import com.anyview.exercise.service.CollegeService;
import com.anyview.exercise.service.CourseService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
@Service
public class CourseServiceImpl extends BaseServiceImpl<Long, Course> implements CourseService {

    @Autowired
    private CourseDao courseDao;

    @Autowired
    private CollegeService collegeService;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = courseDao;
    }

    @Override
    public Course find(Long courseId){
        Course course = super.find(courseId);
        course.setCollegeName(collegeService.find(course.getCollegeId()).getName());
        return course;
    }
}
