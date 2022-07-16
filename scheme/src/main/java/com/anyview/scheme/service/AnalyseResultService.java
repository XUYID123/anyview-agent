package com.anyview.scheme.service;

import com.anyview.dto.UserInfo;
import com.anyview.scheme.service.analyse.AnalyseResult;

import java.util.List;

/**
 * @author dada
 * @date 2022/3/3-14:33
 */
public interface AnalyseResultService {
    /**
     * 设置结果
     * @param result
     * @param userId
     */
    void setResult(AnalyseResult result, Long userId);

    /**
     * 查询该用户的id的解析任务id
     * @param userId
     * @return
     */
    List<AnalyseResult> selectResults(Long userId);
}
