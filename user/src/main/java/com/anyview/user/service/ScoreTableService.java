package com.anyview.user.service;

import com.anyview.entity.ScoreTable;
import com.anyview.service.BaseService;

import java.util.List;
import java.util.Map;


/**
 * @author hjq
 * @date 2023/4/20 20:52
 */
public interface ScoreTableService extends BaseService<Long, ScoreTable> {


    List<ScoreTable> findByParams(Map<String, ?> param);

    Integer findPracticeProportion(Long schemeId, Long classId);

    Integer findProcessProportion(Long schemeId, Long classId);
}
