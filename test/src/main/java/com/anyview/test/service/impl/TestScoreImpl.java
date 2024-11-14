package com.anyview.test.service.impl;

import com.anyview.test.dto.StudentTestStatus;
import com.anyview.test.entity.Test;
import com.anyview.test.entity.TestScore;
import com.anyview.test.mapper.TestMapper;
import com.anyview.test.mapper.TestScoreMapper;
import com.anyview.test.service.TestScoreService;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TestScoreImpl extends ServiceImpl<TestScoreMapper, TestScore> implements TestScoreService {


    @Autowired
    TestMapper testMapper;

    @Override
    public List<TestScore> getStudentScore(Long studentId, Long testId) {
        return this.lambdaQuery().eq(TestScore::getSId, studentId).eq(TestScore::getTestId, testId).list();
    }

    @Override
    public StudentTestStatus getStudentTestStatus(Long studentId, Long testId) {
        List<TestScore> testScores = getStudentScore(studentId, testId);
        Test test = new LambdaQueryChainWrapper<Test>(testMapper).eq(Test::getId, testId).one();
        StudentTestStatus testStatus = new StudentTestStatus();
        testStatus.setScores(testScores.stream().map(StudentTestStatus.Score::of).collect(Collectors.toList()));
        testStatus.setTest(StudentTestStatus.Test.of(test));
        return testStatus;
    }
}
