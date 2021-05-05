package com.anyview.scheme.service;



import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.VisualRelationship;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;


public interface VisualRelationshipService extends BaseService<Long,VisualRelationship> {

    PageInfo<VisualRelationship> findByPage(Integer pageNumber,Integer pageSize,Map<String,Object> map);

    void changeToJSNOArray(VisualRelationship visualRelationship);

    HashMap<String,String> saveList(MultipartFile file);

}
