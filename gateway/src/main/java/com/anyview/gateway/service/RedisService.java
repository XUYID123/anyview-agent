package com.anyview.gateway.service;

import com.anyview.entity.ExamPlan;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/7
 */
public interface RedisService {

    Boolean delete(String key);

    void set(String key, Object object);

    void setExamPlan(ExamPlan examPlan, List<Long> classIds);

    ExamPlan getExamPlan(Long classId);

    Object get(String key);

    boolean setIfAbsent(final String key, Object value, long time);

    boolean expire(String key, long time);
}
