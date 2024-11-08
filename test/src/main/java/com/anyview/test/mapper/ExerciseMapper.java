package com.anyview.test.mapper;

import com.anyview.test.dto.StuTestResultDto;
import com.anyview.test.entity.Exercise;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 郭程朗
 */
public interface ExerciseMapper extends BaseMapper<Exercise> {
    List<StuTestResultDto> getStuTestResultDtoList(@Param("vId") Long vId, @Param("classIds") List<Long> classIds);

    @Select("SELECT test_testclass.class_id FROM test_testclass WHERE test_testclass.test_id = #{testId}")
    List<Long> getTestClassIdList(Long testId);
}
