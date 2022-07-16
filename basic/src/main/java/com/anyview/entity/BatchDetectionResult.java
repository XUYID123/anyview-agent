package com.anyview.entity;

import lombok.Data;

/**
 * 存放批处理TableView每一行的组成数据
 * @Author hwy
 * @Date 2021/4/8
 */

@Data
public class BatchDetectionResult {

    /** 标记符 */
    private Integer id;

    /** 文件夹标记符 */
    private String folderCode;

    /** 相似度 */
    private Double similarity = 0.0;

    /** 相同类型值的个数 */
    private Integer count = 0;

    /** 相同类型值的平均值 */
    private Double avg = 0.0;

    /** 特征值，即sqrt((每个相同类型值-平均值)^2) */
    private Double cluster = 0.0;

    /** 文件A名字 */
    private String fileAname = "";

    /** 文件B名字 */
    private String fileBname = "";

    /** 输出路径 */
    private String outputLocal = "";

}
