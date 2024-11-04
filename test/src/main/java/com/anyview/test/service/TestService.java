package com.anyview.test.service;

import com.anyview.test.entity.Test;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;


/**
 * @author suyiiyii
 */
public interface TestService extends IService<Test> {

    public void createTest(Test test, List<Long> classes);

    public void updateTest(Test test, List<Long> classes);

    public List<Long> getClassesId(Long testId);
}
