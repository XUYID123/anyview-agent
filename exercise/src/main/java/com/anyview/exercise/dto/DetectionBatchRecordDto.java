package com.anyview.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 在线批量检测结果dto
 * @Author hwy
 * @Date 2021/5/27
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionBatchRecordDto {

    /** 被测学生b的姓名 */
    private String sName;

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
