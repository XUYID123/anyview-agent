package com.anyview.dao;

import com.anyview.entity.LabComplete;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author hjq
 * @date 2022/9/19 20:50
 */
public interface LabCompleteDao extends BaseDao<Long, LabComplete>{
    /**
     *根据题目id删除题目的代码补全
     * @param labQuestionId 实验题题目id
     * @return 影响行数
     */
    int deleteByLabQuestionId(@Param("labQuestionId")Long labQuestionId);

    /**
     *根据题目id查找题目的代码补全
     * @param labQuestionId 实验题题目id
     * @return 查找到的LabComplete集合
     */
    List<LabComplete> findByLabQuestionId(@Param("labQuestionId")Long labQuestionId);
}
