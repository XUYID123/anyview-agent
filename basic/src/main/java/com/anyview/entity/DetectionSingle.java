package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 单人检测信息
 * @Author hwy
 * @Date 2021/5/10
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionSingle implements AnyviewEntity {

    /** 单人检测信息表id */
    private String id;

    /** 检测操作者id */
    private Long createId;

    /** 检测时间 */
    private Date createTime;

    /** 被测文件名 */
    private String fileName;

    /** 题目名称 */
    private String pName;

    /** 相似度 */
    private Double similarity;

    /** 相似类型值的个数 */
    private Double count;

    /** 相似类型值的平均值 */
    private Double avg;

    /** 特征值 */
    private Double cluster;

    /** 状态（0不可用，1可用） */
    private Integer status;

    /** clear状态（1正在clear中） */
    private Integer isClearing;

    /** 检测状态（1正在检测中） */
    private Integer isDetecting;
}
