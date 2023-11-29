package com.anyview.dao;

import com.anyview.entity.CourseDesignScore;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author ou`zi`ming
 * @date 2023年11月27日16时
 * discription
 */
public interface CourseDesignScoreDao extends BaseDao<Long, CourseDesignScore>{
    /**
     * 通过班级id和课程设计题题目id查找学生的课程设计题统计数据
     *
     * @param classId       班级id
     * @param courseDesignQuestionId 课程设计题题目id
     * @return 统计数据
     */
    List<CourseDesignScore> findByClassIdAndLabQuestionId(@Param("classId") Long classId, @Param("courseDesignQuestionId") Long courseDesignQuestionId);


}
