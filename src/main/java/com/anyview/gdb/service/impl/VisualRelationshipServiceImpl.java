package com.anyview.gdb.service.impl;
import com.anyview.dao.VisualRelationshipDao;
import com.anyview.entity.VisualRelationship;
import com.anyview.gdb.service.VisualRelationshipService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author: permission
 * @Description:
 * @Date: Create in 12:14 2020/1/13
 * @Modified By:
 */
@Service
public class VisualRelationshipServiceImpl implements VisualRelationshipService {
    private final VisualRelationshipDao visualRelationshipDao;

    @Autowired
    VisualRelationshipServiceImpl(VisualRelationshipDao visualRelationshipDao){
        this.visualRelationshipDao = visualRelationshipDao;
    }


    @Override
    public List<VisualRelationship> getAll() {
        return visualRelationshipDao.getAll();
    }
}
