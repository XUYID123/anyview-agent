package com.anyview.dao;

import com.anyview.entity.DetectionBatch;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author hwy
 * @Date 2021/5/16
 */

public interface DetectionBatchDao extends BaseDao<String, DetectionBatch> {

    Long deleteByBatchCode(@Param("batchCode") String batchCode);

    Long clearById(@Param("id") String id);

    Long clearByBatchCode(@Param("batchCode") String batchCode);

    Long isClearing(@Param("batchCode") String batchCode);

    Long isDetecting(@Param("batchCode") String batchCode);

    List<String> findIdByCode(@Param("batchCode") String batchCode);

    List<DetectionBatch> findBatch(@Param("createId") Long createId,
                                   @Param("type") Integer type,
                                   @Param("status") Integer status,
                                   @Param("isClearing") Integer isClearing);

    List<DetectionBatch> findBatchDetail(@Param("batchCode") String batchCode);


    List<DetectionBatch> getAll();
}
