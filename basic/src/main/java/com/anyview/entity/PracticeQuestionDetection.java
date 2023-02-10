package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author HONOR
 * @date 2023/2/8 19:23
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionDetection implements AnyviewEntity {

    private Long id;

    private Long practiceQuestionId;

    /**
     * 学生相似度版本
     */
    private Long version;
    /**
     * 内容
     */
    private String exerciseContent;
    /** 权重 */
    private   Long weight;
    /**
     * 是否作为检测样本
     */
    private Integer sample;
    /**
     * 相似度最高的版本
     */
    private Long mostSimilarityVersion;
    /**
     * 最大相似度
     */
    private Long mostSimilarity;
    /**
     * 是否弃用
     */
    private Integer enable;

}
