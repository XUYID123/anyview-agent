package com.anyview.websocket.service;

import com.anyview.entity.ExamPlan;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/7
 */
public interface RedisService {

    Boolean delete(String key);

    void set(String key, Object object);

    Object get(String key);

    boolean setIfAbsent(final String key, Object value, long time);

}
