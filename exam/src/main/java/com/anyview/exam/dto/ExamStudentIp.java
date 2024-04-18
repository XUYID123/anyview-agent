package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author: lintao
 * @date: 2024/4/18 18:44
 * @description:
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamStudentIp {
    private Long id;
    private Long studentId;
    private Long examId;
    private String ip;
}
