package com.anyview.exam.service;

import com.anyview.entity.Practice;
import com.anyview.service.BaseService;

/**
 * @author Makonike
 * @date 2021-11-13 16:35
 **/
public interface PracticeService extends BaseService<Long, Practice> {

    /**
     * 添加练习
     * @param practice 练习实体
     */
    Long addPractice(Practice practice);

    /**
     * 删除练习
     * @param practiceId 练习id
     */
    Long deletePractice(Long practiceId);

    /**
     * 修改练习
     * @param practice 练习实体
     */
    Long updatePractice(Practice practice);

    /**
     * 练习提交人数自增
     * @param practiceId 练习id
     */
    void incrSubmitNumber(Long practiceId);

    /**
     * 查询练习的题目数
     * @param practiceId 练习id
     * @return 练习的题目数
     */
    Integer getQuestionNumber(Long practiceId);

    /**
     * 根据参数等值查找
     * @param practice 练习实体
     * @return 练习列表
     */
    boolean checkNameIsSimilar(Practice practice);
}
