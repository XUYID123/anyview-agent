package com.anyview.websocket.service;

import com.anyview.entity.SchemeContentTable;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/11
 */
public interface SchemeContentService extends BaseService<Long, SchemeContentTable> {
    List<SchemeContentTable> getContentBySchemeId(Long schemeId);
}
