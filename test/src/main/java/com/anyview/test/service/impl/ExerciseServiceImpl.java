package com.anyview.test.service.impl;

import com.anyview.test.dto.ExerciseStatusDto;
import com.anyview.test.dto.TestStudentStatusDto;
import com.anyview.test.entity.Exercise;
import com.anyview.test.mapper.ExerciseMapper;
import com.anyview.test.service.ExerciseService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author 23217
 */
@Service
public class ExerciseServiceImpl extends ServiceImpl<ExerciseMapper, Exercise> implements ExerciseService {
    @Autowired
    private ExerciseMapper exerciseMapper;
    @Override
    public List<TestStudentStatusDto> testStatus(Long testId) {
        List<ExerciseStatusDto> exerciseStatusDtos = exerciseMapper.getAllStudentStatus(testId);
        Map<Long, Map<Long, List<ExerciseStatusDto>>> groupByClassAndStudent = exerciseStatusDtos.stream().collect(Collectors.groupingBy(
                ExerciseStatusDto::getClassId,
                Collectors.groupingBy(ExerciseStatusDto::getStudentId)
        ));
        List<TestStudentStatusDto> testStudentStatusDtos = new ArrayList<>();
        for (Map.Entry<Long, Map<Long, List<ExerciseStatusDto>>> entry : groupByClassAndStudent.entrySet()) {
            Long classId = entry.getKey();
            for (Map.Entry<Long, List<ExerciseStatusDto>> studentEntry : entry.getValue().entrySet()) {
                Long studentId = studentEntry.getKey();
                List<ExerciseStatusDto> scores = studentEntry.getValue();
                TestStudentStatusDto testStudentStatusDto = new TestStudentStatusDto();
                testStudentStatusDto.setClassId(classId);
                testStudentStatusDto.setStudentId(studentId);
                List<TestStudentStatusDto.ProblemDto> problemDots = scores.stream()
                        .map(score -> new TestStudentStatusDto.ProblemDto(score.getProblemId(), score.getStatus()))
                        .collect(Collectors.toList());
                testStudentStatusDto.setProblemDots(problemDots);
                testStudentStatusDtos.add(testStudentStatusDto);
            }
        }

        return testStudentStatusDtos;
    }
}
