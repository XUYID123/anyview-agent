package com.anyview.exercise.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.ClassEntity;
import com.anyview.service.BaseService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public interface ClassService extends BaseService<Long, ClassEntity> {

    // xql: 根据多个班级的id查询
    List<ClassEntity> findListByCids(List<Long> classIds);

    /**
     * 获取班级列表
     * @param param schemeId，schoolId，
     * @return
     */
    ResultDto<?> getClassList(Map<String, Object> param);
}
