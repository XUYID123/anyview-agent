package com.anyview.dao;

import com.anyview.entity.PracticeContent;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author Makonike
 * @date 2021-11-19 15:25
 **/
public interface PracticeContentDao{

    /**
     * 删除所有题目联系
     * @param practiceId 练习id
     */
    void deleteAllByPracticeId(@Param("practiceId") Long practiceId);

    /**
     * 通过练习内容id查找练习题id
     * @param contentId 练习内容id
     * @return 练习题id
     */
    Long findIdByPracticeQuestionContentId(@Param("contentId") Long contentId);

    /**
     * 插入已选择的题目
     * @param practiceContents 已选择题目集合
     */
    void insert(@Param("practiceContents") List<PracticeContent> practiceContents);

    /**
     * 选择性修改题目联系
     * @param practiceContent 练习内容
     */
    void update(PracticeContent practiceContent);

    /**
     * 删除已有的题目联系
     * @param practiceQuestionId 题目id
     * @param practiceId         作业id
     */
    void delete(@Param("practiceQuestionId") Long practiceQuestionId, @Param("practiceId") Long practiceId);

    /**
     * 查找某个练习的练习内容
     * @param practiceId 练习id
     * @return 某个练习的练习内容
     */
    List<PracticeContent> selectByPracticeId(@Param("practiceId") Long practiceId);

    /**
     * 根据练习题目id获取练习内容
     * @param practiceQuestionId 练习题id
     * @return 练习内容
     */
    List<PracticeContent> findByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 根据主键查找
     * @param practiceContentId 练习内容主键
     * @return 练习内容
     */
    PracticeContent findByPracticeContentId(Long practiceContentId);

    /**
     * 根据练习id和练习题id找练习内容
     * @param pId   练习id
     * @param pqId  练习题目id
     * @return  练习内容
     */
    PracticeContent findByPracticeIdAndPracticeQuestionId(Long pId, Long pqId);
}
