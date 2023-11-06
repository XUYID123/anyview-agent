package com.anyview.dao;


import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 课程设计题和学校关联的dao
 * @author hxj
 * @date 2023-10-23
 */
public interface CourseDesignQuestionAndSchoolDao {

    /**
     * 添加多个课程设计题-学校关系
     * @param lId : 课程设计题id
     * @param schoolIds : 多个学校id
     * @return : 增加数量
     */
    int inserts(@Param("courseDesignQuestionId") Long lId, @Param("schoolIds") List<Long> schoolIds);


    /**
     * 根据课程设计题-id删除与之相关的课程设计题库-学校关系
     * @param lId: 课程设计题id
     * @return : 删除数目
     */
    int deleteByCourseDesignQuestionId(@Param("courseDesignQuestionId") Long lId);

    /**
     * 根据课程设计题id来获取该课程设计题公开的学校id
     * @param cId 课程设计题id
     * @return 公开学校id
     */
    List<Long> getIdByCourseDesignId(@Param("courseDesignId")Long cId);

    /**
     * 根据实验题id来获取对该实验题公开的学校名称
     * @param courseDesignId 课程设计题id
     * @return 公开的学校名称
     */
    List<String> getNameByCourseDesignId(@Param("courseDesignId")Long courseDesignId);


}
