package com.anyview.test.service.impl;

import com.anyview.test.dto.StuTestResultDto;
import com.anyview.test.entity.Test;
import com.anyview.test.entity.TestClass;
import com.anyview.test.mapper.ExerciseMapper;
import com.anyview.test.mapper.TestClassMapper;
import com.anyview.test.mapper.TestMapper;
import com.anyview.test.service.TestService;
import com.anyview.test.vo.StuTestResultVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author suyiiyii
 */
@Service
public class TestServiceImpl extends ServiceImpl<TestMapper, Test> implements TestService {
    @Autowired
    private TestClassMapper testClassMapper;

    @Autowired
    private ExerciseMapper exerciseMapper;

    @Override
    public void createTest(Test test, List<Long> classes) {

        save(test);
        classes.forEach(classId -> {
            TestClass testClass = new TestClass(null, classId, test.getId());
            testClassMapper.insert(testClass);
        });
    }

    @Override
    public void updateTest(Test test, List<Long> classes) {
        test.setUpdateTime(System.currentTimeMillis());
        updateById(test);

        testClassMapper.delete(new LambdaQueryWrapper<TestClass>().eq(TestClass::getTestId, test.getId()));
        classes.forEach(classId -> {
            TestClass testClass = new TestClass(null, classId, test.getId());
            testClassMapper.insert(testClass);
        });
    }

    @Override
    public List<Long> getClassesId(Long testId) {
        return testClassMapper.selectList(new LambdaQueryWrapper<TestClass>().eq(TestClass::getTestId, testId))
                .stream().map(TestClass::getClassId).collect(Collectors.toList());
    }

    @Override
    public List<StuTestResultVo> getStuTestResult(Test test) {
        List<Long> classIds = exerciseMapper.getTestClassIdList(test.getId());
        List<StuTestResultDto> stuTestResultDtoList = exerciseMapper.getStuTestResultDtoList(test.getVId(),classIds);
        List<StuTestResultVo> stuTestResultVoList = new ArrayList<>();
        for (StuTestResultDto stuTestResultDto : stuTestResultDtoList) {
            StuTestResultVo stuTestResultVo = new StuTestResultVo();
            BeanUtils.copyProperties(stuTestResultDto, stuTestResultVo);
            if (stuTestResultDto.getFirstPastTime() != null) {
                stuTestResultVo.setStatus("通过");
            } else {
                stuTestResultVo.setStatus("未通过");
            }
            stuTestResultVoList.add(stuTestResultVo);
        }
        return stuTestResultVoList;
    }
}
