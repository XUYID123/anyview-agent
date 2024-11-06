package com.anyview.test.mapper;

import com.anyview.test.dto.StuTestResultDto;
import com.anyview.test.entity.Exercise;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 郭程朗
 */
public interface ExerciseMapper extends BaseMapper<Exercise> {
    @Select("SELECT class.Cname,stu.SName,pro.PName,exp.EPName ,ex.Kind,ex.ExerciseStatus FROM exercisetable as ex\n" +
            "INNER JOIN classtable as class ON class.CID = ex.CID\n" +
            "INNER JOIN schemetable as sc ON sc.VID = ex.VID\n" +
            "INNER JOIN problemtable as pro ON pro.PID =ex.PID\n" +
            "INNER JOIN studenttable as stu ON stu.SID =ex.SID\n" +
            "INNER JOIN examplan_classtable as ec ON ec.class_CID = class.CID\n" +
            "INNER JOIN examplantable as exp ON exp.EPID = ec.examplan_EPID\n" +
            "WHERE exp.VID = #{vId} AND exp.VID = ex.VID AND ec.class_CID = #{classId} AND ec.class_CID = ex.CID\n" +
            "ORDER BY ex.SID")
    @Results({
            @Result(property = "className", column = "Cname"),
            @Result(property = "studentName", column = "SName"),
            @Result(property = "testName", column = "EPName"),
            @Result(property = "problemName", column = "PName"),
            @Result(property = "kind", column = "Kind"),
            @Result(property = "exerciseStatus", column = "ExerciseStatus")
    })
    List<StuTestResultDto> getStuTestResultDtoList(Integer vId, Integer classId);
}
