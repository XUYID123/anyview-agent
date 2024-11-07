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
    @Select("SELECT class.Cname AS className,stu.SName AS studentName,pro.PName AS problemName,test.name AS testName,ex.FirstPastTime AS firstPastTime FROM exercisetable as ex\n" +
            "INNER JOIN classtable as class ON class.CID = ex.CID\n" +
            "INNER JOIN schemetable as sc ON sc.VID = ex.VID\n" +
            "INNER JOIN problemtable as pro ON pro.PID =ex.PID\n" +
            "INNER JOIN studenttable as stu ON stu.SID =ex.SID\n" +
            "INNER JOIN test_testclass as tc ON tc.class_id = class.CID\n" +
            "INNER JOIN test_test as test ON test.id = tc.test_id\n" +
            "WHERE test.v_id = #{vId} AND test.v_id = ex.VID\n" +
            "ORDER BY ex.SID, ex.CID")
    List<StuTestResultDto> getStuTestResultDtoList(Long vId);
}
