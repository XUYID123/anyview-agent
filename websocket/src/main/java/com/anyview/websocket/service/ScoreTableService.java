package com.anyview.websocket.service;

import com.anyview.entity.ScoreTable;
import com.anyview.service.BaseService;

/**
 * @Author CZM
 * @create 2020/11/8
 */
public interface ScoreTableService extends BaseService<Long, ScoreTable> {

    ScoreTable findBySVC(Long sId, Long vId, Long cId);


}
