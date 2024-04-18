package com.anyview.exam.service;

import com.anyview.exam.dto.ExamStudentIp;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author: lintao
 * @date: 2024/4/18 19:19
 * @description:
 */
@Service
public interface ExamStudentIPService {

    int insert(ExamStudentIp examStudentIP);

    boolean exists(ExamStudentIp examStudentIP);

    int update(ExamStudentIp examStudentIP);

    List<ExamStudentIp> getExamStudentIPByEpId(Long epId);

}
