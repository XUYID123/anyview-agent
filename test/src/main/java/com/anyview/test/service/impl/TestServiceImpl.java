package com.anyview.test.service.impl;

import com.anyview.test.entity.Test;
import com.anyview.test.entity.TestClass;
import com.anyview.test.mapper.TestClassMapper;
import com.anyview.test.mapper.TestMapper;
import com.anyview.test.service.TestService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author suyiiyii
 */
@Service
public class TestServiceImpl extends ServiceImpl<TestMapper, Test> implements TestService {
    @Autowired
    private TestClassMapper testClassMapper;

    @Override
    public void createTest(Test test, List<Long> classes) {

        save(test);
        classes.forEach(classId -> {
            TestClass testClass = new TestClass(null, classId, test.getId());
            testClassMapper.insert(testClass);
        });
    }
}
