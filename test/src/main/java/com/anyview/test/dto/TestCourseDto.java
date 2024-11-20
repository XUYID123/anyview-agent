package com.anyview.test.dto;

import com.anyview.test.entity.Test;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author suyiiyii
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TestCourseDto extends Test {
    private String courseName;
    private Long questionCount;
    private Long classId;
    private String className;
    private List<TestProblemDto> testProblemList;
}
