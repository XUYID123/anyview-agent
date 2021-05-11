package com.anyview.dao;

import com.anyview.entity.DetectionSingle;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author hwy
 * @Date 2021/5/10
 */

public interface DetectionSingleDao extends BaseDao<Long, DetectionSingle> {

    int saveSingle(DetectionSingle detectionSingle);

    List<DetectionSingle> findByCreateId(@Param("createId") Long createId);
}
