package com.anyview.test.mapper;

import com.anyview.dto.WorktableQuestion;
import com.anyview.test.entity.ProblemTable;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 23217
 */
public interface ProblemMapper extends BaseMapper<ProblemTable> {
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
}
