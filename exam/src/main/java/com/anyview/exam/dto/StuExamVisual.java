package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author: lintao
 * @date: 2023/12/5 16:19
 * @description:
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class StuExamVisual {
    private Long examId;
    private List<Long> classIds;

}
