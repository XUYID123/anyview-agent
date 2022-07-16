package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用于批改练习赋分的数据传输类
 * @author Makonike
 * @date 2022-01-18 21:36
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeScoreDto {

    /** 练习内容id-实体包括练习id和练习题id **/
    private Long practiceContentId;

    /** 学生id **/
    private Long studentId;

    /** 分数 **/
    private Integer score;
}
