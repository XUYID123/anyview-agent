package com.anyview.test.mapper;

import com.anyview.test.dto.ExerciseStatusDto;
import com.anyview.test.entity.Exercise;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 23217
 */
public interface ExerciseMapper extends BaseMapper<Exercise> {
    @Select("SELECT exercisetable.SID AS studentId,exercisetable.CID AS classId,exercisetable.ExerciseStatus AS status,exercisetable.PID AS problemId FROM exercisetable\n" +
            "INNER JOIN test_test ON test_test.v_id = exercisetable.VID\n" +
            "WHERE test_test.id = #{testId}")
    List<ExerciseStatusDto> getAllStudentStatus(Long testId);
}
