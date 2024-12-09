package com.anyview.test.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.anyview.test.dto.StuTestResultDto;
import com.anyview.test.dto.TestDto;
import com.anyview.test.dto.TestStatusDto;
import com.anyview.test.entity.Test;
import com.anyview.test.entity.TestClass;
import com.anyview.test.mapper.ProblemMapper;
import com.anyview.test.mapper.TestClassMapper;
import com.anyview.test.mapper.TestMapper;
import com.anyview.test.mapper.TestScoreMapper;
import com.anyview.test.service.TestService;
import com.anyview.test.vo.StuTestResultVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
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
    private TestScoreMapper testScoreMapper;

    @Autowired
    private TestMapper testMapper;

    @Autowired
    private ProblemMapper problemMapper;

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
    public List<StuTestResultVo> getStuTestResult(Long testId) {
        List<StuTestResultDto> stuTestResultDtoList = testScoreMapper.getStuTestResultDtoList(testId);
        List<StuTestResultVo> stuTestResultVoList = new ArrayList<>();
        for (StuTestResultDto stuTestResultDto : stuTestResultDtoList) {
            StuTestResultVo stuTestResultVo = new StuTestResultVo();
            BeanUtils.copyProperties(stuTestResultDto, stuTestResultVo);
            if (stuTestResultDto.getPassed() == 1) {
                stuTestResultVo.setPassed("通过");
            } else {
                stuTestResultVo.setPassed("未通过");
            }
            stuTestResultVoList.add(stuTestResultVo);
        }
        return stuTestResultVoList;
    }

    @Override
    public TestDto getTestById(Long testId) {
        TestDto testDto = testMapper.getTestById(testId);
        testDto.setClasses(testMapper.getClasses(testId));
        return testDto;
    }

    @Override
    public TestStatusDto getTestStatus(Long testId) {
        List<TestStatusDto.TestClassDto> testClassDto = testMapper.getTestStudent(testId);
        List<TestStatusDto.ProblemDto> problemDto = problemMapper.getAllProblem(testId);
        return new TestStatusDto(testClassDto, problemDto);
    }
}
