package com.anyview.scheme.service.impl;

import com.anyview.dao.VisualTypeDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;
import com.anyview.scheme.service.VisualTypeService;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;

@Service
public class VisualTypeServiceImpl extends BaseServiceImpl<String, VisualType> implements VisualTypeService{

    @Autowired
    VisualTypeDao visualTypeDao;
    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = visualTypeDao;
    }
    @Override
    public int update(VisualType visualType,String originalId){
        HashMap<String,Object> map =new HashMap<>();
        map.put("id",visualType.getId());
        map.put("originalId",originalId);
        map.put("name",visualType.getName());
        map.put("layout",visualType.getLayout());
        map.put("comment",visualType.getComment());
        return  visualTypeDao.updateAllAttribute(map);
    }

    @Override
    public List<VisualType> init(){
        return visualTypeDao.init();

    }
    @Override
    public int check(String original){
        return visualTypeDao.check(original);
    }
}
