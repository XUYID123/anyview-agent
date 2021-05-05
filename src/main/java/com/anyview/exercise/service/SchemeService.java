package com.anyview.exercise.service;

import com.anyview.entity.Scheme;
import com.anyview.service.BaseService;

import java.util.Map;

public interface SchemeService extends BaseService<Long, Scheme> {

    int findNumByVid(Long vid);

    Scheme simpleFind(Long vid);
}
