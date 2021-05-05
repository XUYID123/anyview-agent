package com.anyview.scheme.service;

import com.anyview.entity.VisualType;
import com.anyview.service.BaseService;

import java.util.List;


public interface VisualTypeService extends BaseService<String,VisualType> {

    int update(VisualType visualType,String originalId);

    List<VisualType> init();

    int check(String original);

}