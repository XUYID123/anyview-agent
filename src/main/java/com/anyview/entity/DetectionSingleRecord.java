package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author hwy
 * @Date 2021/5/10
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionSingleRecord implements AnyviewEntity {

    /** 单人检测结果表ID */
    private Long id;

    /** 单人检测信息表ID */
    private String singleId;

    /** 被测文件a名 */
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

}
