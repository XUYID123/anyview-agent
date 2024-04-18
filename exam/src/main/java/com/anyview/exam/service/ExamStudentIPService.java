package com.anyview.exam.service;

import com.anyview.exam.dto.ExamStudentIP;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author: lintao
 * @date: 2024/4/18 19:19
 * @description:
 */
@Service
public interface ExamStudentIPService {

    int insert(ExamStudentIP examStudentIP);

    boolean exists(ExamStudentIP examStudentIP);

    int update(ExamStudentIP examStudentIP);

    List<ExamStudentIP> getExamStudentIPByEpId(Long epId);

}
