package com.anyview.websocket.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.ExamPlanDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.ExamPlan;
import com.anyview.entity.Manager;
import com.anyview.entity.Teacher;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.websocket.service.ExamPlanService;
import com.anyview.websocket.service.ManagerService;
import com.anyview.websocket.service.TeacherService;
import com.anyview.websocket.util.TimeUtil;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author CZM
 * @date 2020/11/6
 */
@Service
public class ExamPlanServiceImpl extends BaseServiceImpl<Long, ExamPlan> implements ExamPlanService {

    @Resource
    private ExamPlanDao examPlanDao;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private ManagerService managerService;



    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = examPlanDao;
    }


    @Override
    public PageInfo<ExamPlan> findByPage(AnyviewPageable pageable) {
        PageInfo<ExamPlan> examPlanPage = super.findByPage(pageable);
        HashMap<String, String> map = new HashMap<>();
        examPlanPage.getList().forEach(e->{
            if(EnumConstants.authorityEnum.teacher.getValue().equals(e.getUpdatePersonRoleId())) {
                e.setUpdatePerson(map.computeIfAbsent(e.getUpdatePersonRoleId()+"_"+e.getUpdatePersonId(), name->{
                    Teacher teacher = teacherService.find(e.getUpdatePersonId());
                    return teacher == null ? "" : teacher.getName();
                }));
            } else {
                e.setUpdatePerson(map.computeIfAbsent(e.getUpdatePersonRoleId()+"_"+e.getUpdatePersonId(), name->{
                    Manager manager = managerService.find(e.getUpdatePersonId());
                    return manager == null ? "" : manager.getName();
                }));
            }
        });
        return examPlanPage;
    }

    @Override
    public Long update(ExamPlan entity) {
        entity.setUpdateDate(new Date());
        return super.update(entity);
    }

    /**
     * 查询班级当前学期正在进行的测验
     * @param classId
     * @return
     */
    @Override
    public List<ExamPlan> findNowByClassId(Long classId) {
        Map<String, Object> params = new HashMap<>(2);
        params.put("classId", classId);
        params.put("status", ExamplanEnum.ExamStatusEnum.starting.getValue());
        Date semesterStartTime = TimeUtil.getStartDate();
        return findList(params).stream().filter(examPlan -> semesterStartTime.before(examPlan.getStartTime()))
                .collect(Collectors.toList());
    }


    /**
     * 根据班级id和作业表id查询ExamPlan
     * @param vId
     * @param classId
     * @return
     */
    @Override
    public ExamPlan findByClassIdAndVID(Long vId, Long classId) {
        return examPlanDao.findByClassIdAndVID(vId,classId);
    }
}
