package com.anyview.test.dto;

import com.anyview.test.entity.Test;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author suyiiyii
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TestDto extends Test {

    // 创建者名称
    private String createPersonName;
    // 课程名称
    private String courseName;
    // 班级id
    private List<ClassDto> classes;
    //作业表名称
    private String schemeName;
}
