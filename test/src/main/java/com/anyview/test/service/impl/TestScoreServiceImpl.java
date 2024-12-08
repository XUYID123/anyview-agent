package com.anyview.test.service.impl;

import com.anyview.test.dto.StudentTestStatus;
import com.anyview.test.dto.TestScoreDto;
import com.anyview.test.dto.TestStudentStatusDto;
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
    @Autowired
    private TestScoreMapper testScoreMapper;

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
    public List<TestStudentStatusDto> testStatus(Long testId) {
        List<TestScoreDto> testScoreDtos = testScoreMapper.getProblemScore(testId);
        Map<Long, Map<Long, List<TestScoreDto>>> groupByClassAndStudent = testScoreDtos.stream().collect(Collectors.groupingBy(
                TestScore::getCId,
                Collectors.groupingBy(TestScore::getSId)
        ));
        List<TestStudentStatusDto> testStudentStatusDtos = new ArrayList<>();
        for (Map.Entry<Long, Map<Long, List<TestScoreDto>>> entry : groupByClassAndStudent.entrySet()) {
            Long classId = entry.getKey();
            for (Map.Entry<Long, List<TestScoreDto>> studentEntry : entry.getValue().entrySet()) {
                Long studentId = studentEntry.getKey();
                Float studentScores = 0.0F;
                List<TestScoreDto> scores = studentEntry.getValue();
                for (TestScoreDto score : scores) {
                    if (score.getPassed() == 1) {
                        studentScores += score.getProblemScore();
                    }
                }
                TestStudentStatusDto testStudentStatusDto = new TestStudentStatusDto();
                testStudentStatusDto.setClassId(classId);
                testStudentStatusDto.setStudentId(studentId);
                List<TestStudentStatusDto.ProblemDto> problemDots = scores.stream()
                        .map(score -> new TestStudentStatusDto.ProblemDto(score.getPId(), score.getPassed()))
                        .collect(Collectors.toList());
                testStudentStatusDto.setPassNum((int) scores.stream().filter(score -> score.getPassed() == 1).count());
                testStudentStatusDto.setProblemDots(problemDots);
                testStudentStatusDto.setScore(studentScores);
                testStudentStatusDtos.add(testStudentStatusDto);
            }
        }

        return testStudentStatusDtos;
    }

}
