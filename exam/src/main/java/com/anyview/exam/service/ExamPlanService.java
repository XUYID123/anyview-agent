package com.anyview.exam.service;

import com.anyview.entity.ExamPlan;
import com.anyview.service.BaseService;

import java.util.List;

public interface ExamPlanService extends BaseService<Long, ExamPlan> {

    Long insert(ExamPlan entity, Long[] classIds);

    /**
     * 更新测验的班级信息
     * @param entity 测验
     * @param classIds 新班级列表
     * @return 更新的数据条数
     */
    Long update(ExamPlan entity, Long[] classIds);

    /**
     * 只用于时间校验任务
     * @return
     */
    List<ExamPlan> taskFind();

    /**
     * 根据测验id查出关联班级id
     * @param epId
     * @return
     */
    List<Long> findClassIdsByEpId(Long epId);

    /**
     * 根据学生id查询他对应的历史测验
     * @param sId
     * @return
     */
    List<ExamPlan> getHistoryExamPlanBySid(Long sId);

    /**
     * 查出更详细信息，包括测验题目数
     * @param epId
     * @return
     */
    ExamPlan findDetailedExamByEpId(Long epId);

    /**
     * 查询班级当前学期历史测验
     * @param classId
     * @return
     */
    List<ExamPlan> findHistroryByClassId(Long classId);

    /**
     * 查询班级当前学期正在进行的测验
     * @param classId
     * @return
     */
    List<ExamPlan> findNowByClassId(Long classId);

    /**
     * 查询班级对应课程的当前学期的历史测验
     * @param classId
     * @param courseId
     * @return
     */
    List<ExamPlan> findHistoryByClassIdAndCourseId(Long classId, Long courseId);


    Integer getCurrentExamStatus(Integer status);

    /**
     * 检测当前测验是否与所属班级的其他测验时间冲突
     * @param EPID 测验id
     * @param examPlanStartTime 测验开始时间
     * @param examPlanEndTime 测验结束时间
     * @param classIds 所属班级ids
     * @return 冲突返回true，否则返回false
     */
    Boolean isConficted(Long EPID, Long examPlanStartTime, Long examPlanEndTime, Long[] classIds);

    ExamPlan findByClassIdAndVID(Long vId, Long classId);

}
