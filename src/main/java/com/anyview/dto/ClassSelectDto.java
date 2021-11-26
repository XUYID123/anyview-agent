package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 练习可选班级下拉框
 * @author Makonike
 * @date 2021-11-26 20:30
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClassSelectDto {

    /** 班级id */
    private Long classId;

    /** 班级名 */
    private String className;

}
