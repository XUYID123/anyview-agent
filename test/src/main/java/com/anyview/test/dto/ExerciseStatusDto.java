package com.anyview.test.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 23217
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExerciseStatusDto {
    private Long studentId;
    private Long classId;
    private Long problemId;
    private Integer status;
}
