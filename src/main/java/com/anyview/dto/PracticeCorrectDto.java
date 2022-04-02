package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 学生练习批改excel导出数据
 * @author Makonike
 * @date 2022-04-02 16:06
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeCorrectDto {

    private String studentNo;

    private String studentName;

    /** 可能有多个班级 **/
    private List<String> className;

    /** 对应的是练习-分数 **/
    private Map<Long, Integer> score;

}
