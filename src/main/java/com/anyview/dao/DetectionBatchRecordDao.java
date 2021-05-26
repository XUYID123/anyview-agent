package com.anyview.dao;

import com.anyview.entity.DetectionBatchRecord;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author hwy
 * @Date 2021/5/16
 */

public interface DetectionBatchRecordDao extends BaseDao<Long, DetectionBatchRecord> {

    Long deleteRecord(@Param("batchId") String batchId);

    List<DetectionBatchRecord> findImportByBatchId(@Param("batchId") String batchId);

    List<DetectionBatchRecord> findOnlineBySP(@Param("batchId") String batchId, @Param("sId") Long sId, @Param("pId") Long pId);

}
