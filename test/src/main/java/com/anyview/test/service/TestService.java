package com.anyview.test.service;

import com.anyview.test.dto.TestDto;
import com.anyview.test.dto.TestStatusDto;
import com.anyview.test.entity.Test;
import com.anyview.test.vo.StuTestResultVo;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;


/**
 * @author suyiiyii
 */
public interface TestService extends IService<Test> {

    public void createTest(Test test, List<Long> classes);

    public void updateTest(Test test, List<Long> classes);

    public List<Long> getClassesId(Long testId);

    public List<StuTestResultVo> getStuTestResult(Long testId);

    public TestDto getTestById(Long testId);

    TestStatusDto getTestStatus(Long testId);
}
