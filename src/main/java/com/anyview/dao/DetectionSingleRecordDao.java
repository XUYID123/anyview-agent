package com.anyview.dao;

import com.anyview.entity.DetectionSingleRecord;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * @Author hwy
 * @Date 2021/5/10
 */

public interface DetectionSingleRecordDao extends BaseDao<Long, DetectionSingleRecord> {

    int saveSingleRecord(DetectionSingleRecord detectionSingleRecord);

    List<DetectionSingleRecord> findBySingleId(@Param("singleId") String singleId);
}
