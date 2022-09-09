package com.anyview.dao;

import com.anyview.entity.DetectionPair;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author hwy
 * @Date 2021/5/12
 */

public interface DetectionPairDao extends BaseDao<Long, DetectionPair> {

    Long clear(@Param("id") Long id);

    Long isClearing(@Param("id") Long id);

    List<DetectionPair> findByCreateId(@Param("createId") Long createId, @Param("status") Integer status);

    Long insertByDifferentStatus(DetectionPair detectionPair);
}
