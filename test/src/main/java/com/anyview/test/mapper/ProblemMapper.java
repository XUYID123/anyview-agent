package com.anyview.test.mapper;

import com.anyview.dto.WorktableQuestion;
import com.anyview.test.entity.Problem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 23217
 */
public interface ProblemMapper extends BaseMapper<Problem> {
    @Select("select problemtable.PID,\n" +
            "\t\tproblemtable.PName,\n" +
            "\t\tproblemtable.PMemo,\n" +
            "\t\tschemecontenttable.Score,\n" +
            "        problemtable.subject,\n" +
            "        problemtable.Degree\n" +
            "\t\tFROM problemtable inner join schemecontenttable on problemtable.PID = schemecontenttable.PID\n" +
            "\t\twhere schemecontenttable.VID = #{vId}\n" +
            "        ORDER BY schemecontenttable.ID")
    List<WorktableQuestion> findByWorkingTableVid(Long vId);

    @Select("<script>" +
            "SELECT schemecontenttable.Score FROM schemecontenttable " +
            "WHERE schemecontenttable.PID IN " +
            "<foreach item='item' index='index' collection='pIds' open='(' separator=',' close=')'>" +
            "#{item}" +
            "</foreach>" +
            "AND schemecontenttable.VID = #{vId}"+
            "</script>")
    List<Float> getStudentCompletedProblemScore(@Param("pIds") List<Long> pIds,@Param("vId") Long vId);
}
