package com.anyview.exercise.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.CodeBase;
import com.anyview.service.BaseService;

/**
 * @author dyr
 * @data 2022/2/20
 * @apiNote
 */
public interface CodeBaseService extends BaseService<Long, CodeBase> {

    /**
     * 批量检测存量数据
     * @param lid 题库id
     * @param pid 对应题目id
     * @return
     */
    ResultDto batchInspection();


    /**
     * 增量检测存数据，并且将最高相似度返回
     * @param pid 题库id
     * @param cid  班级id
     * @param sid  学生id
     * @return
     */
    void  incrementalDetection(Long eid);

}
