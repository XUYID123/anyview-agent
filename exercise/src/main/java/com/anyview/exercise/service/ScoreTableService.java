package com.anyview.exercise.service;

import com.anyview.entity.ScoreTable;
import com.anyview.service.BaseService;

import java.util.Collection;
import java.util.List;

public interface ScoreTableService extends BaseService<Long, ScoreTable> {

    ScoreTable findBySVC(Long studentId,Long schemeId,Long classId);

    List<ScoreTable> findByVidAndCid(Long vid, Long cid);

    void updateAll(List<ScoreTable> scoreTables);
}
