package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.TeacherDao;
import com.anyview.entity.ExamPlan;
import com.anyview.entity.Teacher;
import com.anyview.exam.service.ExamPlanService;
import com.anyview.exam.service.TeacherService;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * @author CZM
 * @create 2021/1/23
 */
@Service
public class TeacherServiceImpl extends BaseServiceImpl<Long, Teacher> implements TeacherService {

    @Resource
    private TeacherDao teacherDao;

    @Autowired
    private ExamPlanService examPlanService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = teacherDao;
    }

    /**
     * 根据班级id查询当前学期教师id
     * @param classId 班级id
     * @return 教师id集合
     */
    @Override
    public List<Long> findByClassId(Long classId) {
        return teacherDao.findByClassId(classId, AnyviewSystemUtil.getThisTerm());
    }

    /**
     * 获取本次测验的发起教师id
     * @param vId 作业表id
     * @param classId 班级id
     * @return 教师id
     */
    @Override
    public Long findTeacherIdByvId(Long vId, Long classId) {
        ExamPlan examPlan = examPlanService.findByClassIdAndVID(vId, classId);
        // 该作业表不是测验的作业表或者当前测验还没开始或已经结束
        if(null == examPlan || IsExamPlanNotStartedOrEnd(examPlan)){
            return null;
        }
        // 如果是校级管理员发布的, 设置为-1
        if(EnumConstants.authorityEnum.schoolManager.getValue().equals(examPlan.getCreatePersonRoleId())){
            return -1L;
        }
        return examPlan.getCreatePersonId();
    }

    /**
     * 判断当前测验是否是还没开始或者已经结束，如果是，返回True，否则返回False
     * @param examPlan
     * @return
     */
    private boolean IsExamPlanNotStartedOrEnd(ExamPlan examPlan){
        return ExamplanEnum.ExamStatusEnum.notStarted.getValue().equals(examPlan.getExamStatus()) || ExamplanEnum.ExamStatusEnum.end.getValue().equals(examPlan.getExamStatus());
    }



}
