package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.scheme.service.AnalyseResultService;
import com.anyview.scheme.service.analyse.AnalyseResult;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static com.anyview.scheme.provider.BeanProvider.*;

/**
 * @author dada
 * @date 2022/3/3-14:35
 */
@Service
public class AnalyseResultServiceImpl implements AnalyseResultService {

    private final String sameKeyPrefix = "question-bank-analyse";

    private final int expireMinutes = 30;

    @Override
    public void setResult(AnalyseResult result, Long userId) {
        String key = userId + "-" + sameKeyPrefix + "-" + result.getTaskId();
        stringRedisTemplate.opsForValue()
                .set(key, JSON.toJSONString(result));

        //这里设计的是每一个记录的存留时间是30分钟 使用redis的过期处理
        stringRedisTemplate.expire(key, expireMinutes, TimeUnit.MINUTES);
    }

    @Override
    public List<AnalyseResult> selectResults(Long userId) {
        Set<String> keys = stringRedisTemplate.keys(userId + "-" + sameKeyPrefix +"-*");

        if(keys != null) {
            List<String> resultsJson = stringRedisTemplate.opsForValue().multiGet(keys);
            List<AnalyseResult> results = JSON.parseArray(Objects.requireNonNull(resultsJson).toString(), AnalyseResult.class);
            //进行排序
            results.sort((r1,r2)-> (int) (r2.getTaskId() - r1.getTaskId()));
            return results;
        } else {
            return Collections.emptyList();
        }
    }
}
