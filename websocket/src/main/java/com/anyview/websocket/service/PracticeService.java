package com.anyview.websocket.service;

import com.anyview.entity.Practice;
import com.anyview.service.BaseService;

import java.util.List;
import java.util.Map;

/**
 * @author Makonike
 * @date 2021-11-13 16:35
 **/
public interface PracticeService extends BaseService<Long, Practice> {



    /**
     * 等值查询
     *
     * @param params 参数
     * @return 练习列表
     */
    List<Practice> findByParams(Map<String, ?> params);




    /**
     * 更改练习状态为已截至
     *
     * @param practiceId 练习id
     */
    void changeStatusToFinish(Long practiceId);



    /**
     * 不带验证获取单个练习
     *
     * @param practiceId 练习id
     * @return 练习
     */
    Practice getPracticeWithoutCheck(Long practiceId);

    /**
     * 自动批改练习（选择题）
     *
     * @param practiceId 练习id
     * @return 是否成功
     */
    boolean autoEvaluatePractice(Long practiceId);

}
