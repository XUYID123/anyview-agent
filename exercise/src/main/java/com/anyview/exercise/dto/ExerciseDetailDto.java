package com.anyview.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;

/**
 * @author linjz
 * @description: 作业表数据导出时每个学生所需的数据
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExerciseDetailDto implements Serializable {
    /** 班级名称 */
    private String className;
    /** 学号 */
    private String username;
    /** 学生id */
    private Long studentId;
    /** 姓名 */
    private String name;
    /** 当天，当周，当月或自定义周期完成题目数 **/
    private Map<Object, Object> questionsNum;

}
