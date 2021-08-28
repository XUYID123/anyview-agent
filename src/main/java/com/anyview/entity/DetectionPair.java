package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 两两检测结果
 * @Author hwy
 * @Date 2021/5/12
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionPair implements AnyviewEntity {

    /** 两两检测结果表ID */
    private Long id;

    /** 检测操作者ID */
    private Long createId;

    /** 检测时间 */
    private Date createTime;

    /** 被测答案a名 */
    private String fileNameA;

    /** 被测文件b名 */
    private String fileNameB;

    /** 题目名称 */
    private String pName;

    /** 相似度 */
    private Double similarity;

    /** 相似类型值的个数 */
    private Integer count;

    /** 相似类型值的平均值 */
    private Double avg;

    /** 特征值 */
    private Double cluster;

    /** 检测结果保存路径 */
    private String path;

    /** 状态（0不可用，1可用） */
    private Integer status;

    /** clear状态（1正在clear中） */
    private Integer isClearing;

}
