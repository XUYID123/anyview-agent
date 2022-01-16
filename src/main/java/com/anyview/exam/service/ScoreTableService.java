package com.anyview.exam.service;

import com.anyview.entity.ScoreTable;
import com.anyview.service.BaseService;

/**
 * @Author CZM
 * @create 2020/11/8
 */
public interface ScoreTableService extends BaseService<Long, ScoreTable> {

    ScoreTable findBySVC(Long sId, Long vId, Long cId);

    void createScoreTable(Long userId, Long vId, Long classId);

    /**
     * 手动更改综合评分
     * @param scoreTable scoreTable
     */
    void updateScore(ScoreTable scoreTable);
}
