package com.anyview.test.service.impl;

import com.anyview.test.dto.StudentTestStatus;
import com.anyview.test.dto.TestStudentDto;
import com.anyview.test.entity.Test;
import com.anyview.test.entity.TestScore;
import com.anyview.test.mapper.ProblemMapper;
import com.anyview.test.mapper.TestMapper;
import com.anyview.test.mapper.TestScoreMapper;
import com.anyview.test.service.TestScoreService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TestScoreServiceImpl extends ServiceImpl<TestScoreMapper, TestScore> implements TestScoreService {
    @Autowired
    TestMapper testMapper;
    @Autowired
    private ProblemMapper problemMapper;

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

    @Override
    public Float studentScore(Long sId, Long cId, Long testId) {
        List<TestScore> testScores = this.list(new LambdaQueryWrapper<TestScore>().eq(TestScore::getSId, sId).eq(TestScore::getCId, cId).eq(TestScore::getTestId, testId).eq(TestScore::getPassed,1));
        List<Long> pIds = testScores.stream().map(TestScore::getPId).collect(Collectors.toList());
        Test test = testMapper.getTestById(testId);
        if (pIds.isEmpty()||test==null){
            return (float) 0;
        }
        List<Float> problemScores = problemMapper.getStudentCompletedProblemScore(pIds,test.getVId());
        return problemScores.stream().reduce(0f, Float::sum);
    }

    @Override
    public List<TestStudentDto> testStatus(Long testId) {
        List<TestScore> testScores = this.list(new LambdaQueryWrapper<TestScore>().eq(TestScore::getTestId, testId));
        Map<Long, Map<Long, List<TestScore>>> groupByClassAndStudent = testScores.stream().collect(Collectors.groupingBy(
                TestScore::getCId,
                Collectors.groupingBy(TestScore::getSId)
        ));
        List<TestStudentDto> testStudentDtos = new ArrayList<>();
        for (Map.Entry<Long, Map<Long, List<TestScore>>> entry : groupByClassAndStudent.entrySet()) {
            Long classId = entry.getKey();
            for (Map.Entry<Long, List<TestScore>> studentEntry : entry.getValue().entrySet()) {
                Long studentId = studentEntry.getKey();
                List<TestScore> scores = studentEntry.getValue();
                TestStudentDto testStudentDto = new TestStudentDto();
                testStudentDto.setClassId(classId);
                testStudentDto.setStudentId(studentId);
                List<TestStudentDto.ProblemDto> problemDots = scores.stream()
                        .map(score -> new TestStudentDto.ProblemDto(score.getPId(), score.getPassed()))
                        .collect(Collectors.toList());

                testStudentDto.setProblemDots(problemDots);
                testStudentDtos.add(testStudentDto);
            }
        }

        return testStudentDtos;
    }

}
