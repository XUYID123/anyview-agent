package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author dyr
 * @data 2022/1/17
 * @apiNote
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CodeBase implements  AnyviewEntity {

    /** 主键 */
    private Integer id;
    /** 题库id */
    private  Long lid;
    /**  题目id */
    private  Integer pid;
    /** 版本号 */
    private  Long version;
    /** 此版本代码内容 */
                                                                     private  String code;
    /** 权重 */
    private   Long weight;
    /** 最大相似度的版本 */
    private  Long mostSimilarityVersion;
    /** 最大相似度 */
    private  Long  mostSimilarity;
    /** 相似度100%的对应版本 */
    private  Long  sameSimilarityVersion;
    /** 是否弃用 */
    private  Integer enable;
}
