package com.anyview.exam.service.Impl;

import com.anyview.dao.ManagerDao;
import com.anyview.entity.Manager;
import com.anyview.exam.service.ManagerService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;

/**
 * @author CZM
 * @create 2021/1/23
 */
@Service
public class ManagerServiceImpl extends BaseServiceImpl<Long, Manager> implements ManagerService {

    @Autowired
    private ManagerDao managerDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = managerDao;
    }
}
