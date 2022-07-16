package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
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
import java.util.List;
import java.util.Objects;

/**
 * @author CZM
 * @create 2021/1/23
 */
@Service
public class TeacherServiceImpl extends BaseServiceImpl<Long, Teacher> implements TeacherService {

    @Autowired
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

    @Override
    public Long findTeacherIdByvId(Long vId, Long classId) {
        ExamPlan examPlan = examPlanService.findByClassIdAndVID(vId, classId);
        // 不是进行中/准备中
        if(examPlan == null || examPlan.getExamStatus() == 2 || examPlan.getExamStatus() == 3){
            return null;
        }
        // 如果是校级管理员发布的, 设置为-1
        if(EnumConstants.authorityEnum.schoolManager.getValue().equals(examPlan.getCreatePersonRoleId())){
            return -1L;
        }
        return examPlan.getCreatePersonId();
    }
}
