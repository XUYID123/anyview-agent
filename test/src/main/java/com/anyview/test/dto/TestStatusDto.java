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
public class TestStatusDto {
    private List<TestClassDto> classDtos;
    private List<ProblemDto> problemName;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TestClassDto{
        private Long classId;
        private Long studentId;
        private String className;
        private String studentName;
        private String studentNum;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ProblemDto{
        private Long pid;
        private String problemName;
        private Float score;
    }
}

