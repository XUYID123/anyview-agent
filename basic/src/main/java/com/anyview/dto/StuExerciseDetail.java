package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author xql
 * @description 按班级批改-学生列表-某道题的详情
 * @date 2020-12-2 20:02
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StuExerciseDetail {
    
    /** 作业答案ID **/
    private Long eid;
    /** 章名 **/
    private String chapter;
    /** 题目id */
    private Long questionId;
    /** 题目编号 **/
    private String questionName;
    /** 题目简介 **/
    private String memo;
    /** 题目难度 **/
    private Integer difficulty;

    /** 编译正确次数 **/
    private Integer cmpRightCount;
    /** 编译错误次数 **/
    private Integer cmpErrorCount;
    /** 运行正确次数 **/
    private Integer runRightCount;
    /** 运行错误次数 **/
    private Integer runErrCount;

    /** 做题时长：秒 **/
    private Long accumTime;
    /** 首次通过时间 **/
    private Date firstPastTime;
    /** 卷面分 **/
    private Float qualityScore;
    /** 态度分 **/
    private Float processScore;

    /**
     * 本题总分
     */
    private Float score;

    /** 是否可修改 0-否 1-是 当scoreTable为人工评卷面分 则不可修改小题卷面分 **/
    private int qualityReadOnly;
    /** 是否可修改 0-否 1-是 当scoreTable为人工评态度分 则不可修改小题态度分 **/
    private int processReadOnly;

    /* 以下为“+”展开详情 */

    /** 题目内容 **/
    private String pSubject;
    /** 系统答案  **/
    private String stdAnswer;
    /** 学生答案 **/
    private String eContent;
    /** 教师评语 **/
    private String eComment;
    /** 错误数据 **/
    private String errorOrder;

    /** 该题目班级平均情况 **/
    private SchemeDetailDto schemeDetailDto;

    /**
     * 最高相似度
     */
    private  Long  maximumSimilarity;

}
