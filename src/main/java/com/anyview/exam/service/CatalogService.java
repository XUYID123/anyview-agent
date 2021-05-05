package com.anyview.exam.service;

import com.anyview.dto.CatalogInfo;
import com.anyview.service.BaseService;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/18
 */
public interface CatalogService extends BaseService<Long, CatalogInfo> {

    List<CatalogInfo> getCatalogs(Long schemeId, Long sid, Long cid);

}
