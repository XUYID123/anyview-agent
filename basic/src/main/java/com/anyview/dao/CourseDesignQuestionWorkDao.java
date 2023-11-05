package com.anyview.dao;

import com.anyview.entity.CourseDesignQuestionWork;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 存放课程设计题目中html内容
 *
 * @author hxj
 * @date 2023-10-23
 */
public interface CourseDesignQuestionWorkDao {

    /**
     * 根据课程设计题删除courseDesignQuestionWork
     * @param courseDesignQuestionId:实验题id
     */
    void deleteByCourseDesignQuestionId(@Param("courseDesignQuestionId") Long courseDesignQuestionId);

    /**
     * 添加一个作业
     * @param courseDesignQuestionWork： 附加作业
     */
    Long insert(CourseDesignQuestionWork courseDesignQuestionWork);

    /**
     * 根据课程设计题id获取其附加的作业
     * @param courseDesignQuestionId 课程设计题id
     * @return 附加的作业列表
     * */
    List<CourseDesignQuestionWork> findByCourseDesignQuestionId(Long courseDesignQuestionId);

}
