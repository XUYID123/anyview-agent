package com.anyview.test.mapper;

import com.anyview.test.dto.StuTestResultDto;
import com.anyview.test.dto.TestScoreDto;
import com.anyview.test.entity.TestScore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 23217
 */
public interface TestScoreMapper extends BaseMapper<TestScore> {
    @Select("SELECT class.Cname AS className,\n" +
            "student.SName AS studentName,\n" +
            "student.Sno AS studentNum,\n" +
            "pro.PName AS problemName,\n" +
            "tt.name as testName,\n" +
            "ts.passed as passed\n" +
            "FROM test_score AS ts \n" +
            "INNER JOIN classtable as class ON class.CID = ts.CID\n" +
            "INNER JOIN test_test as tt ON tt.id = ts.test_id\n" +
            "INNER JOIN studenttable as student ON student.SID = ts.sid\n" +
            "INNER JOIN problemtable AS pro ON pro.PID = ts.pid\n" +
            "INNER JOIN exercisetable as ex ON ex.EID = ts.eid\n" +
            "WHERE ts.test_id = #{testId}\n" +
            "ORDER BY ts.sid,ts.cid")
    List<StuTestResultDto> getStuTestResultDtoList(Long testId);


}
