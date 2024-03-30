package com.anyview.exam.dao;

import com.anyview.exam.dto.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;


/**
 * @author: lintao
 * @date: 2024/3/2 15:28
 * @description:
 */
@Mapper
public interface ExcelMapper {

     List<ExcelData> getSchemeDataExcelByDoAlready(@Param("vidList")List<Integer> vidList,@Param("Tid")Integer Tid);


    List<ExcelData> getSchemeDataExcelByScore(@Param("vidList")List<Integer> vidList,@Param("Tid")Integer Tid);


    List<Integer> getVidListByCourseId( @Param("courseId") Integer courseId,@Param("time")String time ,@Param("teacherId") Integer teacherId);







    //每一个vid的题目数量
    List<ExcelVidTotalNum> getVidTotalNum(@Param("vidList")List<Integer> vidList );

    //cid
    List<Integer> getClassIdByTidAndCourseId(@Param("Tid")Integer Tid,@Param("courseId")Integer courseId,@Param("time")String time );



    //
    List<ExcelStudent> getExcelStudent(@Param("cidList")List<Integer> cidList);

    List<ExcelStudentDo> getExcelStudentDo(@Param("vidList")List<Integer> vidList,@Param("cidList") List<Integer> cidList );


    List<ExcelCidAndVidObject> getCidAndCname(@Param("Tid") Integer tid,@Param("time") String time,
                                              @Param("courseId") Integer courseId );


    List<VidObject> getVidObject(@Param("cid")Integer cid,
                                 @Param("time")String time,
                                 @Param("courseId") Integer courseId,
                                 @Param("Tid")Integer teacherId);


    List<ExcelStudent> getStudentList(@Param("cid")Integer cid,@Param("vidList")List<Integer> list );



    @Update("update exercisetable set EContent = null where EID =241866")
    void test();

}
