package com.anyview.exam.service.Impl;

import com.anyview.dao.CatalogDao;
import com.anyview.dto.CatalogInfo;
import com.anyview.exam.service.CatalogService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/18
 */
@Service
public class CatalogServiceImpl extends BaseServiceImpl<Long, CatalogInfo> implements CatalogService {

    @Resource
    private CatalogDao catalogDao;

    @Override
    protected void setBaseDao() {
        this.baseDao = catalogDao;
    }

    @Override
    public List<CatalogInfo> getCatalogs(Long schemeId, Long sid, Long cid) {
        return catalogDao.getCodeCatalogs(schemeId, sid, cid);
    }
}
