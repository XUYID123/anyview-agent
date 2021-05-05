package com.anyview.gdb.service.impl;

import com.anyview.dao.VisualTypeDao;
import com.anyview.entity.VisualType;
import com.anyview.gdb.service.VisualTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author: permission
 * @Description:
 * @Date: Create in 13:43 2020/1/13
 * @Modified By:
 */
@Service
public class VisualTypeServiceImpl implements VisualTypeService {
    private final VisualTypeDao visualTypeDao;

    @Autowired
    VisualTypeServiceImpl(VisualTypeDao visualTypeDao){
        this.visualTypeDao = visualTypeDao;
    }

    @Override
    public VisualType getByID(String id) {
        return visualTypeDao.getByID(id);
    }

    @Override
    public List<VisualType> getAll() {
        return visualTypeDao.getAll();
    }
}
