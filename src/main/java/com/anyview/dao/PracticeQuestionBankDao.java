package com.anyview.dao;

import com.anyview.entity.PracticeQuestionBank;

/**
 * 练习题库dao
 * @author fzw
 * @date 2021-11-01 21:02
 */
public interface PracticeQuestionBankDao extends BaseDao<Long, PracticeQuestionBank> {

    /**
     * 根据练习题库名称来获取其id
     * @param name 练习题库名称
     * @return 对应id
     */
    Long findIdByName(String name);
}
