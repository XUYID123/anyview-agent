package com.anyview.test.service;

import com.anyview.test.dto.StudentTestStatus;
import com.anyview.test.dto.TestStudentStatusDto;
import com.anyview.test.entity.TestScore;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface TestScoreService extends IService<TestScore> {

    List<TestScore> getStudentScore(Long studentId, Long testId);

   StudentTestStatus getStudentTestStatus(Long studentId, Long testId);

   Float studentScore(Long sId,Long cId,Long testId);

    void reportFinish(Long testId, Long sid, Long takeTime);
}
