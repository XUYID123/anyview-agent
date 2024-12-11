package com.anyview.test.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author 23217
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TestStudentStatusDto {
    private Long classId;
    private Long studentId;
    List<ProblemDto> problemDots;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ProblemDto{
        private Long pid;
        private Integer status;
    }
}
