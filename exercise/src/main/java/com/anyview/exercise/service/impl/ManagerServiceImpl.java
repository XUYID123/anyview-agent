package com.anyview.exercise.service.impl;

import com.anyview.dao.ManagerDao;
import com.anyview.entity.Manager;
import com.anyview.exercise.service.ManagerService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;

/**
 * @Author hwy
 * @Date 2021/7/17
 */

@Service
public class ManagerServiceImpl extends BaseServiceImpl<Long, Manager> implements ManagerService {
    @Autowired
    private ManagerDao managerDao;
    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = this.managerDao;
    }
}
