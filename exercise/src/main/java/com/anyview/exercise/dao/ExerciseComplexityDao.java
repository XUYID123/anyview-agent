package com.anyview.exercise.dao;


import com.anyview.exercise.entity.ExerciseComplexity;
import com.anyview.exercise.entity.ExerciseScoringCriteria;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ExerciseComplexityDao extends BaseMapper<ExerciseComplexity> {

    String EID = "eid";

    /**
     * 查询学生作业评分标准
     * @param cid 班级id
     * @param vid 作业表id
     * @return 结果集合
     */
    List<ExerciseComplexity> selectEscByCidAndVid(@Param("cid") Long cid ,@Param("vid") Long vid);

    ExerciseComplexity findByEid(@Param("eid") Long eid);



}
