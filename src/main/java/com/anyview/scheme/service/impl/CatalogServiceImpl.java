package com.anyview.scheme.service.impl;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dao.BaseDao;
import com.anyview.dao.CatalogDao;
import com.anyview.dto.CatalogInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ClassEntity;
import com.anyview.scheme.service.CatalogService;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.utils.SchemeApplicationHelper;
import com.anyview.service.BaseService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-04-10 22:56
 */
@Service
@Transactional
public class CatalogServiceImpl extends BaseServiceImpl<Long,CatalogInfo> implements CatalogService {

    @Autowired
    private CatalogDao catalogDao;

    @Autowired
    private ClassService classService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = catalogDao;
    }

    @Override
    public List<CatalogInfo> getCatalogs(Long schemeId, Long sid, Long cid) {
        return catalogDao.getCatalogs(schemeId, sid, cid);
    }

    @Override
    public List<CatalogInfo> getCatalogBySchemeIdAndStudentIdAndClassId(Long schemeId, Long studentId, Long classId){
        //获取虚拟目录
        return catalogDao.getCatalogs(schemeId,studentId,classId);
    }

}
