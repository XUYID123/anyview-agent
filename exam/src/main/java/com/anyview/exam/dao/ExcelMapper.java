package com.anyview.exam.dao;

import com.anyview.exam.dto.ExcelData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * @author: lintao
 * @date: 2024/3/2 15:28
 * @description:
 */
@Mapper
public interface ExcelMapper {

    public List<ExcelData> getSchemeDataExcelByDoAlready(@Param("vidList")List<Integer> vidList,@Param("Tid")Integer Tid);


    List<ExcelData> getSchemeDataExcelByScore(@Param("vidList")List<Integer> vidList,@Param("Tid")Integer Tid);


    List<Integer> getVidListByCourseId( @Param("courseId") Integer courseId,@Param("time")String time ,@Param("teacherId") Integer teacherId);

}
