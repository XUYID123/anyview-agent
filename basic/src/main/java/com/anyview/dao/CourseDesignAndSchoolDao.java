package com.anyview.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author cjm
 * @date 2023-10-21 21:39
 */
public interface CourseDesignAndSchoolDao {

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
