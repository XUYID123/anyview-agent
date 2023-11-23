package com.anyview.dao;

import com.anyview.entity.CourseDesignQuestionComplete;
import org.apache.ibatis.annotations.Param;

import java.util.List;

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

    /**
     *根据题目id查找题目的代码补全
     * @param courseDesignQuestionId 课程设计题题目id
     * @return 查找到的CourseDesignComplete集合
     */
    List<CourseDesignQuestionComplete> findByCourseDesignQuestionId(@Param("courseDesignQuestionId") Long courseDesignQuestionId);
}
