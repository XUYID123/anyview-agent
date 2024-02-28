package com.anyview.scheme.service;

import com.anyview.entity.Question;
import com.anyview.entity.SchemeContentTable;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;
import java.util.List;
import java.util.Map;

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
	Integer addQuestionToScheme(Long schemeId, List<Long> questionIds, List<Float> scores);

    /**
     * 根据题目列表和作业表id删除content
     * @param schemeId 作业表id
     * @param questionIdList 题目ids
     */
	void deleteAll(Long schemeId, List<Long> questionIdList);

    /**
     * 获取编程题作业表题目列表
     * @param pageNumber :
     * @param pageSize :
     * @param params :
     * @return 作业表已选题目列表
     */
    PageInfo<Question> findCodeSchemeContent(Integer pageNumber, Integer pageSize, Map<String, Object> params);

    /**
     * 根据作业表id获取所有题目id
     * @param schemeId 作业表id
     * @return 实验题列表
     */
    List<Long> findQuestionBySchemeId(Long schemeId);
}
