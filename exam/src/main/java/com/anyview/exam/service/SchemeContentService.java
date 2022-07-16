package com.anyview.exam.service;

import com.anyview.entity.SchemeContentTable;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/11
 */
public interface SchemeContentService extends BaseService<Long, SchemeContentTable> {

    void insert(Long schemeId, Long[] questionIds, Float[] questionScores);

    void update(Long schemeId, Long[] questionIds, Float[] questionScores);

    List<SchemeContentTable> getContentBySchemeId(Long schemeId);
}
