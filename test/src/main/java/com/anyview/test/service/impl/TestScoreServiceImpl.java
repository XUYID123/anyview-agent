package com.anyview.test.service.impl;

import com.anyview.test.dto.StudentTestStatus;
import com.anyview.test.entity.StudentFinishReport;
import com.anyview.test.entity.Test;
import com.anyview.test.entity.TestScore;
import com.anyview.test.mapper.ProblemMapper;
import com.anyview.test.mapper.StudentFinishReportMapper;
import com.anyview.test.mapper.TestMapper;
import com.anyview.test.mapper.TestScoreMapper;
import com.anyview.test.service.TestScoreService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TestScoreServiceImpl extends ServiceImpl<TestScoreMapper, TestScore> implements TestScoreService {
    @Autowired
    TestMapper testMapper;
    @Autowired
    private ProblemMapper problemMapper;
    @Autowired
    private TestScoreMapper testScoreMapper;

    @Autowired
    private StudentFinishReportMapper studentFinishReportMapper;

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
        if (studentFinishReportMapper.selectCount(new LambdaQueryWrapper<StudentFinishReport>().eq(StudentFinishReport::getTestId, testId).eq(StudentFinishReport::getSid, studentId)) > 0) {
            testStatus.setFinished(1);
            StudentFinishReport studentFinishReport = studentFinishReportMapper.selectOne(new LambdaQueryWrapper<StudentFinishReport>().eq(StudentFinishReport::getTestId, testId).eq(StudentFinishReport::getSid, studentId));
            testStatus.setFinishAt(studentFinishReport.getFinishAt());
            testStatus.setTakeTime(studentFinishReport.getTakeTime());
        } else {
            testStatus.setFinished(0);
            testStatus.setFinishAt(-1L);
        }
        return testStatus;
    }

    @Override
    public Float studentScore(Long sId, Long cId, Long testId) {
        List<TestScore> testScores = this.list(new LambdaQueryWrapper<TestScore>().eq(TestScore::getSId, sId).eq(TestScore::getCId, cId).eq(TestScore::getTestId, testId).eq(TestScore::getPassed, 1));
        List<Long> pIds = testScores.stream().map(TestScore::getPId).collect(Collectors.toList());
        Test test = testMapper.getTestById(testId);
        if (pIds.isEmpty() || test == null) {
            return (float) 0;
        }
        List<Float> problemScores = problemMapper.getStudentCompletedProblemScore(pIds, test.getVId());
        return problemScores.stream().reduce(0f, Float::sum);
    }


    @Override
    public void reportFinish(Long testId, Long sid, Long takeTime) {
        if (studentFinishReportMapper.selectCount(new LambdaQueryWrapper<StudentFinishReport>().eq(StudentFinishReport::getTestId, testId).eq(StudentFinishReport::getSid, sid)) > 0) {
            return;
        }
        // 添加一条这样子的记录，代表已经交卷
        studentFinishReportMapper.insert(new StudentFinishReport(null, testId, sid, System.currentTimeMillis(), 1L,takeTime));
    }


}
