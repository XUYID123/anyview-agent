package com.anyview.dao;

import com.anyview.entity.DetectionSingle;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author hwy
 * @Date 2021/5/10
 */

public interface DetectionSingleDao extends BaseDao<String, DetectionSingle> {

    Long clear(@Param("id") String id);

    Long isClearing(@Param("id") String id);

    Long isDetecting(@Param("id") String id);

    Long updateData(DetectionSingle single);

    List<DetectionSingle> findByCreateId(@Param("createId") Long createId,
                                         @Param("status") Integer status,
                                         @Param("isClearing") Integer isClearing);
}
