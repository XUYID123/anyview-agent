package com.anyview.scheme.service;

import com.anyview.entity.CourseDesignQuestion;
import com.anyview.entity.CourseDesignSchemeContent;
import com.anyview.entity.LabSchemeContent;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;

import java.util.List;
import java.util.Map;

/**
 * 课程设计作业表内容的service
 * @author hxj
 * @date 2023-11-15
 */
public interface CourseDesignSchemeContentService extends BaseService<Long, CourseDesignSchemeContent> {

    /**
     * 添加课程设计题到作业表
     * @param schemeId: 作业表id
     * @param questionIds: 题目id
     * @return 添加题目数量
     */
    Integer addCourseDesignQuestionToScheme(Long schemeId, List<Long> questionIds, List<Float> scores);

    /**
     * 删除scheme中多个题目
     * @param schemeId schemeId
     * @param questionIdList 题目ids
     */
    void deleteAll(Long schemeId, List<Long> questionIdList);

    /**
     * 获取课程设计题作业表题目列表
     * @param pageNumber :
     * @param pageSize :
     * @param params :
     * @return 作业表已选题目列表
     */
    PageInfo<CourseDesignQuestionDto> findCourseDesignSchemeContent(Integer pageNumber, Integer pageSize, Map<String, Object> params);

}
