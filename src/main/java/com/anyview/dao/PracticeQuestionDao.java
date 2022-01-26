package com.anyview.dao;

import com.anyview.entity.PracticeQuestion;
import io.jsonwebtoken.impl.crypto.MacProvider;

import java.util.List;
import java.util.Map;

/**
 * 练习题dao
 * @author fzw
 * @date 2021-11-01 19:27
 */

public interface PracticeQuestionDao extends BaseDao<Long, PracticeQuestion> {

    /**
     * 练习题库id来获取该练习题库下的练习题id
     * @param bankId :
     * @return :
     */
    List<Long> findIdByQuestionBankId(Long bankId);

    /**
     * 获取简单的练习题
     * @param params :
     * @return :
     */
    List<PracticeQuestion> findSimplePracticeQuestionByPage(Map<String, Object> params);

    /**
     * 根据章节和题库来获取所有该章节下的练习题的number
     * @param chapter:
     * @param bankId :
     * @return :
     */
    List<String> findNameByChapterAndQuestionBankId(String chapter, Long bankId);

    /**
     * 更新练习题编号
     * @param name 练习题编号
     * @param id：练习题id
     * @return ：
     */
    Integer updateName(String name, Long id);

    /**
     * 通过练习题id来获取练习题的解析id
     * @param practiceQuestionId 练习题id
     * @return 解析id
     */
    Long findSolutionId(String practiceQuestionId);
}
