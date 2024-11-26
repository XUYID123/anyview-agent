package com.anyview.test.mapper;

import com.anyview.test.entity.StudentTable;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 23217
 */
public interface StudentMapper extends BaseMapper<StudentTable> {
    @Select("SELECT * FROM studenttable\n" +
            "INNER JOIN class_studenttable ON class_studenttable.SID = studenttable.SID\n" +
            "WHERE class_studenttable.CID = #{classId}")
    List<StudentTable> findByClassId(Long classId);
}
