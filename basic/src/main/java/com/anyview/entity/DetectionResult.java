package com.anyview.entity;

import com.anyview.utils.similarCalculations.MatchedTileSet;
import lombok.Data;

/**
 * 存储两个源文件之间的相似度检测的结果
 * @Author hwy
 * @Date 2021/4/8
 */

@Data
public class DetectionResult {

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

    /** 文件A信息 */
    private FileText batchFileTextA = null;

    /** 文件B信息 */
    private FileText batchFileTextB = null;

    public DetectionResult(String fileNameA,String fileNameB,String fileTextA, String fileTextB, MatchedTileSet matches, double similarity) {	//修改过fileTextA
        this.fileNameA=fileNameA;
        this.fileNameB=fileNameB;
        this.fileTextA = fileTextA;
        this.fileTextB = fileTextB;
        this.matches = matches;
        this.similarity = similarity;
    }

    public DetectionResult(FileText batchFileTextA, FileText batchFileTextB, MatchedTileSet matches, double similarity) {
        this.batchFileTextA = batchFileTextA;
        this.batchFileTextB = batchFileTextB;
        this.matches = matches;
        this.similarity = similarity;
    }

}
