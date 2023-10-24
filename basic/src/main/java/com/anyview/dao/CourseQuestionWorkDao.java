package com.anyview.dao;

import com.anyview.entity.CourseDesignQuestionWork;
import com.anyview.entity.LabQuestionWork;
import org.apache.ibatis.annotations.Param;

/**
 * 存放课程设计题目中html内容
 *
 * @author hxj
 * @date 2023-10-23
 */
public interface CourseQuestionWorkDao{

    /**
     * 根据课程设计题删除courseDesignQuestionWork
     * @param courseDesignQuestionId:实验题id
     */
    void deleteByCourseQuestionId(@Param("courseDesignQuestionId") Long courseDesignQuestionId);

    /**
     * 添加一个作业
     * @param courseDesignQuestionWork： 附加作业
     */
    Long insert(CourseDesignQuestionWork courseDesignQuestionWork);
}
