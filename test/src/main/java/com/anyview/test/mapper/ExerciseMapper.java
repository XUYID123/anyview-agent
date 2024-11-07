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
    @Select("SELECT class.Cname,stu.SName,pro.PName,test.name ,ex.FirstPastTime FROM exercisetable as ex\n" +
            "INNER JOIN classtable as class ON class.CID = ex.CID\n" +
            "INNER JOIN schemetable as sc ON sc.VID = ex.VID\n" +
            "INNER JOIN problemtable as pro ON pro.PID =ex.PID\n" +
            "INNER JOIN studenttable as stu ON stu.SID =ex.SID\n" +
            "INNER JOIN test_testclass as tc ON tc.class_id = class.CID\n" +
            "INNER JOIN test_test as test ON test.id = tc.test_id\n" +
            "WHERE test.v_id = #{vId} AND test.v_id = ex.VID AND tc.class_id = #{classId} AND tc.class_id = ex.CID\n" +
            "ORDER BY ex.SID")
    @Results({
            @Result(property = "className", column = "Cname"),
            @Result(property = "studentName", column = "SName"),
            @Result(property = "testName", column = "name"),
            @Result(property = "problemName", column = "PName"),
            @Result(property = "firstPastTime", column = "FirstPastTime"),
    })
    List<StuTestResultDto> getStuTestResultDtoList(Integer vId, Integer classId);
}
