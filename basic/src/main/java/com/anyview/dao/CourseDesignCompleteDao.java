package com.anyview.dao;

import com.anyview.entity.CourseDesignComplete;
import com.anyview.entity.LabComplete;

/**
 * @author cjm
 * @date 2023-10-28 20:21
 */
public interface CourseDesignCompleteDao extends BaseDao<Long, CourseDesignComplete> {

    /**
     * 根据课程设计题id删除题目代码补全
     * @param courseDesignId 课程设计题id
     * @return 影响行数
     * */
    int deleteByCourseDesignId(Long courseDesignId);

}
