package com.anyview.exam.service;

import com.anyview.entity.Scheme;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author CZM
 * @date 2020/11/9
 */
public interface SchemeService extends BaseService<Long, Scheme> {

    Scheme findAndCatalog(Long schemeId, Long sId, Long classIds);

    /**
     * 根据班级去获取该班级的所有作业表
     * @param classId 班级id
     * @return 作业表信息
     */
    List<Scheme> findByClassId(Long classId);
}
