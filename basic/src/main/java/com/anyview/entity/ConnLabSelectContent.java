package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Makonike
 * @date 2022-05-01 20:26
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ConnLabSelectContent {

    private Long connLabSelectContent;

    /** 实验题id **/
    private Long labQuestionId;

    /** 练习题id **/
    private Long practiceQuestionId;

    /** 在一道实验题里面该练习题的顺序（序号） **/
    private Integer order;

    /** 该题分值 **/
    private Integer point;
}
