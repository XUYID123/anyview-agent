package com.anyview.exam.dao;

import com.anyview.exam.dto.*;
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


    //每一个vid的题目数量
    List<ExcelVidTotalNum> getVidTotalNum(@Param("vidList")List<Integer> vidList );


    //
    List<ExcelStudent> getExcelStudent(@Param("cidList")List<Integer> cidList);




    List<ExcelCidAndVidObject> getCidAndCname(@Param("Tid") Integer tid,@Param("time") String time,
                                              @Param("courseId") Integer courseId );


    List<VidObject> getVidObject(@Param("cid")Integer cid,
                                 @Param("time")String time,
                                 @Param("courseId") Integer courseId,
                                 @Param("Tid")Integer teacherId);


    List<ExcelStudent> getStudentListDoNum(@Param("cid")Integer cid,@Param("vidList")List<Integer> list );


    List<ExcelStudent> getStudentListScore(@Param("cid")Integer cid,@Param("vidList")List<Integer> list );



}
