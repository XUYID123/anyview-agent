package com.anyview.dao;

import com.anyview.entity.CourseDesignQuestionComplete;

/**
 * @author cjm
 * @date 2023-11-05 11:16
 */
public interface CourseDesignQuestionCompleteDao extends BaseDao<Long, CourseDesignQuestionComplete> {

    /**
     * 根据课程设计题id删除题目代码补全
     * @param courseDesignQuestionId 课程设计题id
     * @return 影响行数
     * */
    int deleteByCourseDesignQuestionId(Long courseDesignQuestionId);

}
