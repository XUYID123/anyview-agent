package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author hjq
 * @date 2022/9/19 19:45
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Complete implements AnyviewEntity{
    /** 自动补全的主键id*/
    private Long id;

    /** 代码提示*/
    private String value;

    /** 权重分数*/
    private Integer score;

    /** 题目id*/
    private Long pid;

}
