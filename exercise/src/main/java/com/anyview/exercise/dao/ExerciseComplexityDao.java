package com.anyview.exercise.dao;


import com.anyview.exercise.entity.ExerciseComplexity;
import com.anyview.exercise.entity.ExerciseScoringCriteria;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ExerciseComplexityDao extends BaseMapper<ExerciseComplexity> {

    String EID = "eid";

    /**
     * 查询学生作业评分标准
     * @param pids 题目id
     * @param cid 班级id
     * @param vid 作业表id
     * @return 结果集合
     */
    @Select("<script>select e.EID ,e.PID ,e.RunErrCount ,e.RunRightCount ,e.CmpCount ,e.CmpRightCount," +
            "e.CmpErrorCount ,e.ExerciseStatus ,e.AccumTime , e.Score ,e.qualityScore ,e.processScore," +
            "e.ManualQualityScore , e.ManualProcessScore," +
            " c.cyclomatic_complexity , c.data_structure_complexity , c.fanin_fanout_complexity ," +
            "c.halstead_complexity,  c.nested_complexity , c.time_complexity , c.space_complexity " +
            "from exercisetable e  left join exercise_complexity c on e.EID = c.eid where e.PID in " +
            "<foreach item='pid' index='index' collection='pids'  open='(' separator=',' close=')'> #{pid}  </foreach>" +
            "and e.CID = ${cid} and e.VID =${vid} </script>")
    List<ExerciseScoringCriteria> selectEscByPidsAndCid(@Param("pids")List<Long> pids ,@Param("cid") Long cid ,@Param("vid") Long vid);

}
