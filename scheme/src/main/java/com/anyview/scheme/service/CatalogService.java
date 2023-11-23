package com.anyview.scheme.service;

import com.anyview.dto.CatalogInfo;
import com.anyview.service.BaseService;
import java.util.List;
import java.util.Map;

public interface CatalogService extends BaseService<Long, CatalogInfo> {

	/**
	 * 根据当前用户信息和作业表id获取编程题虚拟目录内容
	 * @param schemeId  作业表id
	 * @param studentId ：
	 * @param classId ：
	 * @return 虚拟目录列表
	 */
	List<CatalogInfo> getCodeCatalogs(Long schemeId, Long studentId, Long classId);


    /**
     * 获取学生实验题做题目录
     * @param schemeId  作业表id
     * @param studentId ：
     * @param classId ：
     * @return 虚拟目录列表
     */
	List<CatalogInfo> getLabCatalogs(Long schemeId, Long studentId, Long classId);

	/**
	 * 获取学生做题目录
	 * @param schemeId 作业表id
	 * @param sid 学生id
	 * @param classId 课程id
	 * @return 虚拟作业表信息
	 */
    List<Map<String, Object>> getCatalogs(
            Long schemeId,
            Long sid,
            Long classId
    );

	/**
	 * 获取学生课程设计题做题目录
	 * @param schemeId  作业表id
	 * @param studentId ：
	 * @param classId ：
	 * @return 虚拟目录列表
	 */
	List<CatalogInfo> getCourseDesignCatalogs(Long schemeId, Long studentId, Long classId);
}
