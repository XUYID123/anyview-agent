package com.anyview.scheme.service;

import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.Course;
import com.anyview.entity.KnowledgePoint;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author pyc
 * @date 2020/11/7 17:45
 */
public interface KnowledgePointService extends BaseService<Long, KnowledgePoint> {

	KnowledgePoint findByNumber(String number);

	//模糊查询知识点
	PageInfo<KnowledgePoint> findListLikeName(AnyviewPageable pageable);

	public List<KnowledgePoint> findBySectionId(Long systemCourseId);

	/**
	 * 获取整个知识点树
	 * @return 课程列表（中包含章节知识点）
	 */
	List<Map<String,Object>> getKnowledgePointTree();
}
