package com.anyview.test.dto;

import com.anyview.test.entity.Test;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TestCourseDto extends Test {
    private String courseName;
    private Long questionCount;
}
