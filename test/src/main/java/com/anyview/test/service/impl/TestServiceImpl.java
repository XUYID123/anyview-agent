package com.anyview.test.service.impl;

import com.anyview.test.entity.Test;
import com.anyview.test.mapper.TestMapper;
import com.anyview.test.service.TestService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * @author suyiiyii
 */
@Service
public class TestServiceImpl extends ServiceImpl<TestMapper, Test> implements TestService {
}
