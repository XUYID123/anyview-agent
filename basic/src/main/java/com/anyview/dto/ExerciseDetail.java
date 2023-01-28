package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * @author jingshanccc
 * @description: 批改作业-学生做题情况
 * @create: 2020-09-22 17:39
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExerciseDetail implements Serializable {

    /** 作业答案ID */
    private Long eid;
    /** 班级名称 */
    private String className;
    /** 学号 */
    private String username;
    /** 学生id */
    private Long studentId;
    /** 姓名 */
    private String name;
    /** 性别 */
    private String sex;
    /** 学生答案 */
    private String eContent;
    /** 是否通过 2-已通过 */
    private Integer exerciseStatus;
    /** 编译正确次数 **/
    private Integer cmpRightCount;
    /** 编译错误次数 **/
    private Integer cmpErrorCount;
    /** 运行正确次数 **/
    private Integer runRightCount;
    /** 运行正确次数 **/
    private Integer runErrCount;
    /** 教师评注（评语） */
    private String comment;
    /** 未通过测试数据 */
    private String errorOrder;
    /** 做题时长（秒） */
    private Long accumTime;
    /** 首次完成时间 */
    private Date firstPastTime;
    /** 卷面分 */
    private Float qualityScore;
    /** 态度分 */
    private Float processScore;

    /**
     * 编程分
     */
    private Float programScore;

    /** 是否可修改 0-否 1-是 当scoreTable为人工评卷面分 则不可修改小题卷面分 */
    private int qualityReadOnly = 1;
    /** 是否可修改 0-否 1-是 当scoreTable为人工评态度分 则不可修改小题态度分 */
    private int processReadOnly = 1;

    /**
     * 最大代码相似度
     */
    private Long maximumSimilarity;

    public ExerciseDetail(Long eid, String className, String username, Long studentId, String name, String sex, String eContent, Integer exerciseStatus, Date firstPastTime, Long maximumSimilarity) {
        this.eid = eid;
        this.className = className;
        this.username = username;
        this.studentId = studentId;
        this.name = name;
        this.sex = sex;
        this.eContent = eContent;
        this.exerciseStatus = exerciseStatus;
        this.firstPastTime = firstPastTime;
        this.maximumSimilarity = maximumSimilarity;
    }
}
