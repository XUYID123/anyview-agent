package com.anyview.user.service.impl;

import com.anyview.entity.*;
import com.anyview.user.service.*;
import com.anyview.user.utils.RedisStrongUtil;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.support.ScheduledMethodRunnable;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author junfu
 * @description
 * @date 2021/5/29 17:21
 */
@Component
@Transactional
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
    @Autowired
    private ManagerService managerService;

    private Long majorId;

    private Long teacherId;

    private Manager superManager;

    @PostConstruct
    private void init(){
        majorId=majorService.find("name","游客专业").getId();
        teacherId=teacherService.find("username","00006173").getId();
        superManager=managerService.find("username","admin");
    }

    @Override
    public Long getClassId(String courseName){
        handleClass(courseName);
        return  Long.parseLong(String.valueOf(RedisStrongUtil.hget(courseName,"id")));
    }

    public void handleClass(String courseName){
        Map<String, Object> classInfo = (Map)RedisStrongUtil.hmget(courseName);
        if (CollectionUtils.isEmpty(classInfo)){
            iterateClass(courseName,1L);
        }else if ((Integer)RedisStrongUtil.hget(courseName,"count")>=50){
            iterateClass(courseName,(Long)classInfo.get("num")+1);
        }else {
            RedisStrongUtil.hincr(courseName,"count",1D);
        }
    }

    @Override
    public void iterateClass(String courseName,Long num) {
        ClassEntity classEntity = new ClassEntity(null,courseName+num+"班",majorId,
                    Calendar.getInstance().get(Calendar.YEAR),null,null,null,null);

        classEntity.setIdOfCreatedBy(superManager.getId());
        classEntity.setIdOfUpdatedBy(superManager.getId());
        classEntity.setCreatedDate(new Date());
        classEntity.setUpdatedDate(new Date());
        classEntity.setEnabled(true);
        classService.insert(classEntity);
        Long schemeId= schemeService.find("name",courseName+"作业表（游客）").getId();
        Long courseId= courseService.find("name",courseName+"（游客）").getId();

        addCourseArrange(classEntity.getId(),courseId,schemeId);
        addCourseArrangeAndScheme(classEntity.getId(),courseId,schemeId);

        Map<String,Object> classInfo=new HashMap<>();
        classInfo.put("id",classEntity.getId());
        classInfo.put("num",num);
        classInfo.put("count",1);
        RedisStrongUtil.hmset(courseName,classInfo);
    }

    public void addCourseArrange(Long classId,Long courseId,Long schemeId) {
        CourseArrange courseArrange = new CourseArrange(null,classId,courseId,teacherId, AnyviewSystemUtil.getThisTerm(),schemeId,
                null,null,null ,null,null,null,null,null);
        courseArrange.setIdOfCreatedBy(superManager.getId());
        courseArrange.setIdOfUpdatedBy(superManager.getId());
        courseArrange.setRoleIdOfCreatedBy(superManager.getRoleId());
        courseArrange.setRoleIdOfUpdatedBy(superManager.getRoleId());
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
