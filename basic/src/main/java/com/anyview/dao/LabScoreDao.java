package com.anyview.dao;

import com.anyview.entity.LabScore;
import org.apache.ibatis.annotations.Param;

/**
 * @author Makonike
 * @date 2022-05-09 21:33
 **/
public interface LabScoreDao extends BaseDao<Long, LabScore> {

    /**
     * 通过实验题答案id查找学生的实验题统计数据
     * @param leId 实验题答案id
     * @param sId  学生id
     * @return 统计数据
     */
    LabScore findByLabExerciseIdAndStudentId(@Param("labExerciseId") Long leId, @Param("studentId") Long sId);

    /**
     * 自增实验题统计数据中练习题的提交次数
     * @param labScoreId 实验题统计数据id
     */
    void increSubmitNumber(@Param("labScoreId") Long labScoreId);
}
