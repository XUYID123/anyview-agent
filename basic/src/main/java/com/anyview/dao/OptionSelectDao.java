package com.anyview.dao;

import com.anyview.entity.OptionSelect;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-05-13 20:38
 **/
public interface OptionSelectDao {

    /**
     * 批量插入选项
     * @param options 选项
     */
    void insertBatch(@Param("options") List<OptionSelect> options);

    /**
     * 查找某个选择题的所有选项
     * @param practiceQuestionId 问题id
     * @return 选项集合
     */
    List<OptionSelect> findListByLabPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 删除某个选择题的所有选项
     * @param practiceQuestionId 选择题id
     */
    void dropAllByQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 获取某道练习题的选项数目
     * @param practiceQuestionId 练习题id
     * @return 选项数目
     */
    Integer findOptionsNumberByQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);
}
