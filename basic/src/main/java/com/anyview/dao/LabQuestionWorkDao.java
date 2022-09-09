package com.anyview.dao;

import com.anyview.entity.LabQuestionWork;

import java.util.List;

/**
 * 实验题内容相关dao
 * @author fzw
 * @date 2022-05-24 20:04
 */
public interface LabQuestionWorkDao {

    /**
     * 根据题目获取实验附加的作业
     * @param labQuestionId： 实验题id
     * @return ：附加的作业列表
     */
    List<LabQuestionWork> findByLabQuestionId(Long labQuestionId);


    /**
     * 添加一个作业
     * @param labQuestionWork： 附加作业
     */
    Long insert(LabQuestionWork labQuestionWork);

    /**
     * 根据实验题删除labQuestionWork
     * @param labQuestionId:实验题id
     */
    void deleteByLabQuestionId(Long labQuestionId);
}
