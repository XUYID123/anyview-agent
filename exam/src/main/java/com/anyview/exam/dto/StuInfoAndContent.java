package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author lzy
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StuInfoAndContent {
    private Long studentId;
    private String name;
    private String username;
    private Integer loginStatus;
    private String exerciseContent;
}
