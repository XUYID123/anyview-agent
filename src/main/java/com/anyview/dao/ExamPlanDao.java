package com.anyview.dao;


import com.anyview.entity.ExamPlan;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

public interface ExamPlanDao extends BaseDao<Long, ExamPlan>{


	/**
	 *	关联班级
	 */
	void insertExamPlanClass(@Param("epId") Long epId, @Param("classIds") Long[] classIds);

	/**
	 *	删除关联班级
	 */
	void deleteExamPlanClass(@Param("epId") Long epId, @Param("cId") Long cId);


	List<String> findClassNameByEpId(Long epId);

	/**
	 * 周期任务查询，用于时间校验，转状态更新
	 * @return
	 */
	List<ExamPlan> taskFind();

	/**
	 * 根据测验id查询班级id
	 * @param epId
	 * @return
	 */
	List<Long> findClassIdsByEpId(Long epId);

	/**
	 * 根据开始方式和多个班级id查找测验的开始时间和持续时间
	 * @param kind
	 * @param classIds
	 * @return
	 */
	List<ExamPlan> findByClassesAndKind(Integer kind, Integer examStatus, Long[] classIds);

    ExamPlan findByClassIdAndVID(Long vId, Long classId);
}
