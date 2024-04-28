package com.anyview.dao;

import com.anyview.entity.LabSchemeContentFinishTime;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
* @author cjm
* @createDate 2024-04-28 17:06:35
*/
public interface LabSchemeContentFinishTimeDao extends BaseMapper<LabSchemeContentFinishTime> {

    LabSchemeContentFinishTime findBySchemeIdAndLabQuestionId(Long schemeId, Long labQuestionId);
}




