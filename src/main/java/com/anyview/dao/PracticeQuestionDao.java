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
     * @param questionBankId :
     * @return :
     */
    List<Long> findIdByQuestionBankId(Long questionBankId);

    /**
     * 获取简单的练习题
     * @param params :
     * @return :
     */
    List<PracticeQuestion> findSimplePracticeQuestionByPage(Map<String, Object> params);

    /**
     * 根据章节和题库来获取所有该章节下的练习题的number
     * @param chapter:
     * @param questionBankId :
     * @return :
     */
    List<String> findNumberByChapterAndQuestionBankId(String chapter, Long questionBankId);

    /**
     * 更新练习题number
     * @param number number
     * @param id：练习题id
     * @return ：
     */
    Integer updateNumber(String number, Long id);
}
