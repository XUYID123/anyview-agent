package com.anyview.user.service.impl;

import com.anyview.entity.ClassEntity;
import com.anyview.entity.CourseArrange;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.user.service.*;
import com.anyview.user.utils.RedisStrongUtil;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.support.ScheduledMethodRunnable;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;

/**
 * @author junfu
 * @description
 * @date 2021/5/29 17:21
 */
@Component
public class AutoClassHandlerImpl implements AutoClassHandler {

    @Autowired
    private ClassService classService;
    @Autowired
    private MajorService majorService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private TeacherService teacherService;
    @Autowired
    private SchemeService schemeService;
    @Autowired
    private CourseArrangeService courseArrangeService;
    @Autowired
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;

    private Long majorId;

    private Long teacherId;


    @PostConstruct
    private void init(){
        majorId=majorService.find("name","游客专业").getId();
        teacherId=teacherService.find("name","苏庆").getId();
    }

    @Override
    public Long getClassId(String courseName){
        handleClass(courseName);
        return (Long)RedisStrongUtil.hget(courseName,"id");
    }

    private void handleClass(String courseName){
        ClassEntity classEntity=null;
        Long num=null;

        Object typeClass = RedisStrongUtil.hmget(courseName);
        if (typeClass==null){
            classEntity = new ClassEntity(null,courseName+"1班",majorId,
                    Calendar.getInstance().get(Calendar.YEAR),null,null,null,null);
        }else if ((int)RedisStrongUtil.hget("courseName","count")>=50){
            Map<String,Object> classInfo=(Map<String, Object>) typeClass;
            num=(Long)classInfo.get("num")+1;

            classEntity = new ClassEntity(null,courseName+num+"班",
                    majorId,Calendar.getInstance().get(Calendar.YEAR),
                    null,null,null,null);
        }else {
            return;
        }
        classEntity.setCreatedDate(new Date());
        classEntity.setUpdatedDate(new Date());
        classEntity.setEnabled(true);
        classService.insert(classEntity);

        Long schemeId= schemeService.find("name",courseName+"作业表(游客)").getId();
        Long courseId= courseService.find("name",courseName+"(游客)").getId();

        addCourseArrange(classEntity.getId(),courseId,schemeId);
        addCourseArrangeAndScheme(classEntity.getId(),courseId,schemeId);

        Map<String,Object> classInfo=new HashMap<>();
        classInfo.put("id",classEntity.getId());
        classInfo.put("num",num==null?1:num);
        classInfo.put("count",0);

        RedisStrongUtil.hmset(courseName,classInfo);
    }

    @Override
    public void initClass(String courseName) {

        ClassEntity classEntity = new ClassEntity(null,courseName+"1班",majorId,
                Calendar.getInstance().get(Calendar.YEAR),null,null,null,null);
        classEntity.setCreatedDate(new Date());
        classEntity.setUpdatedDate(new Date());
        classEntity.setEnabled(true);
        classService.insert(classEntity);

        Long schemeId= schemeService.find("name",courseName+"作业表(游客)").getId();
        Long courseId= courseService.find("name",courseName+"(游客)").getId();

        addCourseArrange(classEntity.getId(),courseId,schemeId);
        addCourseArrangeAndScheme(classEntity.getId(),courseId,schemeId);

        Map<String,Object> classInfo=new HashMap<>();
        classInfo.put("id",classEntity.getId());
        classInfo.put("num",1);
        classInfo.put("count",0);

        RedisStrongUtil.hmset(courseName,classInfo);
    }

    @Override
    public void iterateClass(String courseName) {
        Object typeClass = RedisStrongUtil.hmget(courseName);
        Map<String,Object> classInfo=(Map<String, Object>) typeClass;
        Long num=(Long)classInfo.get("num")+1;

        ClassEntity classEntity = new ClassEntity(null,courseName+num+"班",
                majorId,Calendar.getInstance().get(Calendar.YEAR),
                null,null,null,null);
        classEntity.setCreatedDate(new Date());
        classEntity.setUpdatedDate(new Date());
        classEntity.setEnabled(true);
        classService.insert(classEntity);

        Long schemeId= schemeService.find("name",courseName+"作业表(游客)").getId();
        Long courseId= courseService.find("name",courseName+"(游客)").getId();

        addCourseArrange(classEntity.getId(),courseId,schemeId);
        addCourseArrangeAndScheme(classEntity.getId(),courseId,schemeId);

        classInfo.put("id",classEntity.getId());
        classInfo.put("num",num);
        classInfo.put("count",0);
        RedisStrongUtil.hmset(courseName,classInfo);
    }


    public void addCourseArrange(Long classId,Long courseId,Long schemeId) {
        CourseArrange courseArrange = new CourseArrange(null,classId,courseId,teacherId, AnyviewSystemUtil.getThisTerm(),schemeId,
                null,null,null ,null,null,null,null);
        courseArrange.setCreatedDate(new Date());
        courseArrange.setUpdatedDate(new Date());
        courseArrange.setEnabled(true);

        courseArrangeService.insert(courseArrange);
    }

    public void addCourseArrangeAndScheme(Long classId,Long courseId,Long schemeId){
        Map<String,Object> params=new HashMap<>();
        params.put("classId",classId);
        params.put("courseId",courseId);

        CourseArrangeAndScheme courseArrangeAndScheme = new CourseArrangeAndScheme(courseArrangeService.find(params).getId(),classId,schemeId);
        courseArrangeAndSchemeService.insert(courseArrangeAndScheme);
    }

}
