package com.anyview.exam.service;

import com.anyview.entity.Scheme;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/9
 */
public interface SchemeService extends BaseService<Long, Scheme> {

    Scheme findAndCatalog(Long schemeId, Long sId, Long classIds);
}
