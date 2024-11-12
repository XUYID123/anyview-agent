package com.anyview.test.service.impl;

import com.anyview.test.entity.TestScore;
import com.anyview.test.mapper.TestScoreMapper;
import com.anyview.test.service.TestScoreService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

@Service
public class TestScoreImpl extends ServiceImpl<TestScoreMapper, TestScore> implements TestScoreService {

}
