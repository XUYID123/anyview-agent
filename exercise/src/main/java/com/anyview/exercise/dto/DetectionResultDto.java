package com.anyview.exercise.dto;

import com.anyview.utils.similarCalculations.MatchedTileSet;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 代码检测结果dto
 * @Author hwy
 * @Date 2021/4/12
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionResultDto {

    /** 相似度 */
    private double similarity = 0.0;

    /** 相同类型值的个数 */
    private int count = 0;

    /** 相同类型值的平均值 */
    private double avg = 0.0;

    /** 特征值，即sqrt((每个相同类型值-平均值)^2) */
    private double cluster = 0.0;

    /** 存放两篇文档所有匹配字符对 */
    private MatchedTileSet matches = null;

    /** 文件A信息 */
    private String fileTextA = null;

    /** 文件B信息 */
    private String fileTextB = null;

    /** 文件A名字 */
    private String fileNameA = null;

    /** 文件B名字 */
    private String fileNameB = null;

    /** 检测报告路径 */
    private String path;

}
