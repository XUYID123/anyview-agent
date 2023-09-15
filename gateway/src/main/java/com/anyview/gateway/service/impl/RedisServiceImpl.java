package com.anyview.gateway.service.impl;

import com.anyview.constants.ExamplanEnum;
import com.anyview.entity.ExamPlan;
import com.anyview.gateway.service.RedisService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * @author CZM
 * @date 2020/11/7
 */
@Service
public class RedisServiceImpl implements RedisService {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public Boolean delete(String key) {
        return redisTemplate.delete(key);
    }

    @Override
    public void set(String key, Object object) {
        redisTemplate.opsForValue().set(key, object);
    }

    @Override
    public void setExamPlan(ExamPlan examPlan, List<Long> classIds) {
        if (ExamplanEnum.ExamStatusEnum.end.getValue().equals(examPlan.getExamStatus())) {
            for (Long classId : classIds) {
                delete(ExamplanEnum.EXAMPLAN_REDIS_PRE + classId);
            }
        } else {
            for (Long classId : classIds) {
                redisTemplate.opsForValue().set(ExamplanEnum.EXAMPLAN_REDIS_PRE + classId, examPlan, examPlan.getDuration() * 60 - examPlan.getDoneTime() + 30, TimeUnit.SECONDS);
            }
        }
    }

    @Override
    public ExamPlan getExamPlan(Long classId) {
        return (ExamPlan) redisTemplate.opsForValue().get(ExamplanEnum.EXAMPLAN_REDIS_PRE + classId);
    }

    @Override
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    @Override
    public boolean setIfAbsent(final String key, Object value, long time) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, value, time, TimeUnit.SECONDS));
    }

    /**
     * 指定缓存失效时间
     *
     * @param key  key
     * @param time time
     */
    @Override
    public boolean expire(String key, long time) {
        try {
            if (time > 0) {
                redisTemplate.expire(key, time, TimeUnit.SECONDS);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
