package com.anyview.scheme.service;

import com.anyview.dto.CatalogInfo;
import com.anyview.service.BaseService;

import java.util.List;

public interface CatalogService extends BaseService<Long, CatalogInfo> {

	/**
	 * 根据当前用户信息和作业表id获取虚拟目录内容
	 * @param schemeId  作业表id
	 * @param studentId
	 * @param classId
	 * @return 虚拟目录列表
	 */
	List<CatalogInfo> getCatalogBySchemeIdAndStudentIdAndClassId(Long schemeId, Long studentId, Long classId);

	/**
	 * 根据作业表id，学生id，课程id获取虚拟作业表 获取学生做题详细信息(编译正确次数、通过时间等信息---exercise表)
	 * @param schemeId 作业表id
	 * @param sid 学生id
	 * @param classId 课程id
	 * @return 虚拟作业表信息
	 */
	List<CatalogInfo> getCatalogs(
			Long schemeId,
			Long sid,
			Long classId
	);



}
