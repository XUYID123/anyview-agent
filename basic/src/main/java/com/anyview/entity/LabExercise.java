package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * @author Makonike
 * @date 2022-05-01 19:10
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabExercise implements AnyviewEntity {

    private Long id;

    private Long studentId;

    private Long classId;

    /** 作业表id **/
    private Long schemeId;

    /** 实验题题目id **/
    private Long questionId;

    /** 教师批注，采用XML格式 **/
    private String exerciseComment;

    /** 累计时间，以秒为单位 **/
    private Long accumTime = 0L;

    /** 得分 **/
    private Float score;

    /** 运行正确次数 **/
    private Integer runErrorCount;

    /** 运行错误次数 **/
    private Integer runRightCount;

    /** 编译错误次数 **/
    private Integer cmpErrorCount;

    /** 编译正确次数 **/
    private Integer cmpRightCount;

    /** 开启调试次数 **/
    private Integer debugCount;

    /** 最后提交时间 **/
    private Date lastTime;

    private Date createTime;

    /** 书面分 **/
    private Float pageScore;

    /** 质量分 **/
    private Float qualityScore = 0f;

    /** 过程分 **/
    private Float processScore = 0f;

    /** 质量分自动评分：0/null自动，1手动 **/
    private Integer manualQualityScore;

    /** 质量分自动评分：0/null自动，1手动 **/
    private Integer manualProcessScore;

    /** 态度分 **/
    private Float attitudeScore;

    private String watchPoints;

    private Integer exceptionCount;

    private Integer manualPaperScore;

    private Integer manualAttitudeScore;

    /** 更新时间 **/
    private Date updateTime;

    /** 该实验状态 0-未开始 1-进行中 2-已通过 **/
    private Integer exerciseStatus;

    /** 批注阅读状态 **/
    private Integer commentStatus;

    /** 逻辑删除标志位 1-未删除 0-已删除 **/
    private Integer enabled;

    public LabExercise(Long studentId, Long classId, Long schemeId, Long questionId, Float score, Date createTime, Integer exerciseStatus) {
        this.studentId = studentId;
        this.classId = classId;
        this.schemeId = schemeId;
        this.questionId = questionId;
        this.score = score;
        this.createTime = createTime;
        this.exerciseStatus = exerciseStatus;
    }

    //*****************************非数据库字段*****************************

    /** 总运行次数 **/
    private Integer runCount;

    /** 总编译次数 **/
    private Integer cmpCount;

    /**
     * 单级文件目录下 代码信息列表
     */
    private List<CodeContent> codeContentList;
}
