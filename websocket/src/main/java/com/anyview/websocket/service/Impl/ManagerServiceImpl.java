package com.anyview.websocket.service.Impl;

import com.anyview.dao.ManagerDao;
import com.anyview.entity.Manager;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import com.anyview.websocket.service.ManagerService;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

/**
 * @author CZM
 * @create 2021/1/23
 */
@Service
public class ManagerServiceImpl extends BaseServiceImpl<Long, Manager> implements ManagerService {

    @Resource
    private ManagerDao managerDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = managerDao;
    }

    @Override
    public List<Long> findByClassId(Long classId) {
        return managerDao.findByClassId(classId, AnyviewSystemUtil.getThisTerm());
    }

    @Override
    public List<Long> findAllSuperAdminIds() {
        return managerDao.findSuperAdminIds();
    }


}
