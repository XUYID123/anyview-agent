package com.anyview.scheme.service;

import com.anyview.entity.SchemeContentTable;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-18 23:19
 */
public interface SchemeContentService extends BaseService<Long, SchemeContentTable>{

    /**
     * 根据schemeid获取content
     * @param schemeId ：
     * @return ：
     */
	List<SchemeContentTable> getContentBySchemeId(Long schemeId);

    /**
     * 添加编程题到作业表
     * @param schemeId: 作业表id
     * @param questionIds: 题目id
     * @param scores: 题目分值
     * @return 添加题目数量
     */
	Integer addQuestionToScheme(Long schemeId,List<Long> questionIds,List<Float> scores);

    /**
     * 根据题目列表和作业表id删除content
     * @param schemeId 作业表id
     * @param questionIdList 题目ids
     */
	void deleteAll(Long schemeId,List<Long> questionIdList);


}
