package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 课程设计题
 * @author 王子晴
 * @create 2023-10-16-17:20
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CourseDesignExercise implements AnyviewEntity{
    private Long id;
    private Integer studentId;
    private Integer classId;
    private Integer questionId;
    /** 作业表id **/
    private Long schemeId;
    /** 得分 **/
    private Float score;

    /** 运行正确次数 **/
    private Integer runRightCount;

    /** 完成该题所用的所有时间，以秒为单位 **/
    private Integer accumTime;

    /** 运行次数 **/
    private Integer runCount;

    /** 运行错误次数 **/
    private Integer runErrCount;

    /** 教师批注,采用XML格式 **/
    private String exerciseComment;

    /** 最后提交时间 **/
    private Date lastTime;

    private Date createTime;

    /** 逻辑删除标志位 1-未删除 0-已删除 **/
    private Integer enabled;

    /** 书面分 **/
    private Float pageScore;

    private Integer cmpCount;

    /** 编译错误次数 **/
    private Integer cmpErrorCount;

    /** 编译正确次数 **/
    private Integer cmpRightCount;

    private Integer manualPaperScore;

    private Integer manualAttitudeScore;

    /** 开启调试次数 **/
    private Integer debugCount;

    /**
     * 观察点
     * json
     */
    private String watchPoints;

    /** 批注阅读状态 **/
    private Integer commentStatus;

    /** 态度分 **/
    private Float attitudeScore;

    private String errorOrder;

    private Integer exceptionCount;

    /** 更新时间 **/
    private Date updateTime;

    /** 该实验状态 0-未开始 1-进行中 2-已通过 **/
    private Integer exerciseStatus;


    //*****************************非数据库字段*****************************


    /*状态*/
    private Integer exerciseStatus;

    /**
     * 单级文件目录下 代码信息列表
     */
    private List<CourseDesignCodeContent> codeContentList;


    public CourseDesignExercise(Long studentId, Long classId, Long schemeId, Long questionId, Float score, Date createTime, Integer exerciseStatus) {
        this.studentId = studentId.intValue();
        this.classId = classId.intValue();
        this.schemeId = schemeId;
        this.questionId = questionId.intValue();
        this.score = score;
        this.createTime = createTime;
        this.exerciseStatus = exerciseStatus;
    }
}
