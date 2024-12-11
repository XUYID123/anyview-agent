package com.anyview.test.service;

import com.anyview.test.dto.TestStudentStatusDto;
import com.anyview.test.entity.Exercise;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * @author 23217
 */
public interface ExerciseService extends IService<Exercise> {
    List<TestStudentStatusDto> testStatus(Long testId);
}
