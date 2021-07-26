package com.anyview.dao;

import com.anyview.entity.DetectionSingle;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author hwy
 * @Date 2021/5/10
 */

public interface DetectionSingleDao extends BaseDao<String, DetectionSingle> {

    Long clear(@Param("id")String id);

    Long isClearing(@Param("id")String id);

    List<DetectionSingle> findByCreateId(@Param("createId") Long createId, @Param("status") Integer status);
}
