package com.anyview.websocket.service;

import com.anyview.entity.ExamPlan;
import com.anyview.service.BaseService;

import java.util.List;

public interface ExamPlanService extends BaseService<Long, ExamPlan> {


    /**
     * 查询班级当前学期正在进行的测验
     * @param classId
     * @return
     */
    List<ExamPlan> findNowByClassId(Long classId);


    /**
     * 根据班级id和作业表id查询ExamPlan
     * @param vId
     * @param classId
     * @return
     */
    ExamPlan findByClassIdAndVID(Long vId, Long classId);

}
