package com.anyview.exam.dao;

import com.anyview.exam.dto.StuExamVisualFromExamDto;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * @author: lintao
 * @date: 2023/12/4 22:05
 * @description:
 */
@Mapper
public interface StuExamVisualFromExamMapper extends BaseMapper<StuExamVisualFromExamDto> {


    List<StuExamVisualFromExamDto> test();

}
