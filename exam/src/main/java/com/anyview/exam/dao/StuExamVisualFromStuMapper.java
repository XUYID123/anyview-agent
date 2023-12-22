package com.anyview.exam.dao;

import com.anyview.exam.dto.StuExamVisual;
import com.anyview.exam.dto.StuExamVisualFromStuDto;
import com.anyview.exam.dto.StuPracticeVisualDto;
import com.anyview.exam.dto.VisualResult;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author: lintao
 * @date: 2023/11/28 20:57
 * @description:
 */
@Mapper
public interface StuExamVisualFromStuMapper extends BaseMapper<StuExamVisualFromStuDto> {


     List<StuExamVisualFromStuDto> selectDataFromExamAndStudent(@Param("StuExamVisual")StuExamVisual stuExamVisual);



}
