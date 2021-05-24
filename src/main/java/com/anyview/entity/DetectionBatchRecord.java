package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author hwy
 * @Date 2021/5/16
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionBatchRecord implements AnyviewEntity {

    /** 批量检测结果表ID */
    private Long id;

    /** 批量检测信息表ID */
    private String batchId;

    /** 题目ID（在线检测该项非空） */
    private Long pId;

    /** 被测学生a的SID（在线检测该项非空） */
    private Long sIdA;

    /** 被测学生b的SID（在线检测该项非空） */
    private Long sIdB;

    /** 被测答案a名（上传检测该项非空） */
    private String fileNameA;

    /** 被测文件b名（上传检测该项非空） */
    private String fileNameB;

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
