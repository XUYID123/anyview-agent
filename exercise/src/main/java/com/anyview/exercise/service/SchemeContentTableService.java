package com.anyview.exercise.service;

import com.anyview.entity.SchemeContentTable;
import com.anyview.service.BaseService;

import java.util.List;

public interface SchemeContentTableService extends BaseService<Long, SchemeContentTable> {

    List<SchemeContentTable> findList(Long schemeId);

    // xql: 根据作业表id查出对应schemeContentTables及其problems
    List<SchemeContentTable> findByVidClean(Long vid);

    int getCountByVid(Long vid);

    int getLabCountByVid(Long vid);

    int getCourseDesignCountBySchemeId(Long vid);

    /**
     * 根据作业表id获取所有SchemeContentTable
     * @param vId 作业表id
     * @return
     */
    List<SchemeContentTable> getContentByvId(Long vId);
}
