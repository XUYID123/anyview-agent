package com.anyview.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * Exercise - 映射到数据库exercisetable
 * @author wjh
 */
@Data
@AllArgsConstructor
@JsonIgnoreProperties(value = {
        "enalbed",
        "content",
        "firstPastCode",
        "lastPastCode"
})
public class ExerciseVersion implements AnyviewEntity {
    /**
     * 多版本保存的主键id
     *
     */
    private Long exerciseVersionId;

    /**
     * 学生ID
     */
    private Long sid;

    /**
     * 作业表ID
     */
    private Long vid;

    /**
     * 题目ID
     */
    private Long pid;





    /**
     * 班级ID
     */
    private Long cid;

    /**
     * 版本号
     */
    private Long version;

    /**
     * 是否自动保存 是的话 1 不是 0
     */
    private Integer autoSave;

    /**
     * 是否编译成功
     */
    private Integer isCompileSuccess;

    /**
     * 是否运行成功
     */
    private Integer isRightSuccess;

    /**
     * 作业表类型
     */
    private Integer kind;

    /**
     * 答案内容
     */
    private String content;

    /**
     * 教师批注
     */
    private String comment;

    /**
     * 批注状态
     */
    private Integer commentStatus;

    /**
     * 完成题目所花时间（秒）
     */
    private Long accumTime = 0L;

    /**
     * 首次完成时间
     */
    private Date firstPastTime;

    /**
     * 删除标志位
     */
    private Boolean enabled;

    /**
     * 综合分
     */
    private Float score = 0f;

    /**
     * 质量分
     */
    private Float qualityScore = 0f;

    /**
     * 过程分
     */
    private Float processScore = 0f;

    private String examCode;

    /**
     * 运行错误次数
     **/
    private Integer runErrCount = 0;

    /**
     * 编译次数
     **/
    private Integer cmpCount = 0;

    /**
     * 编译正确次数
     **/
    private Integer cmpRightCount = 0;

    /**
     * 编译错误次数
     **/
    private Integer cmpErrorCount = 0;

    /**
     * 运行正确次数
     **/
    private Integer runRightCount = 0;


    /**
     * 代码保存时间
     */
    private Date createTime;

    /**
     * 错误测试数据集合
     **/
    private String errorOrder;

    /**
     * 质量分自动评分：0/null自动，1手动
     */
    private Integer manualQualityScore;

    /** 过程分自动评分：0/null自动，1手动 **/
    private Integer manualProcessScore;

    /** 0-未开始 1-进行中 2-已通过 **/
    private Integer exerciseStatus;

    // 通过率
    private Float passPercent;

    private Long firstPastTimeStamp;

    //班级
    private String className;

    private String username;

    private String name;

    private String sex;

    /**
     * 最高相似度
     */
    private  Long  maximumSimilarity;

    /**
     * 最高相似度版本
     */
    private Long mostSimilarVersion;

    private String firstPastCode;

    private String lastPastCode;

    private int rightDataCount;

    private int errorDataCount;

    private long random;

    private Date randomUpdateTime;

    private String breakpoints;

    private String watchpoints;

    private int exceptionCount;


    public ExerciseVersion() {
        createTime = new Date();
    }

    public ExerciseVersion(Long vid,
                           Long pid,
                           String econtent,
                           Long sid,
                           Long cid) {
        this();
        this.vid = vid;
        this.pid = pid;
        this.content = econtent;
        this.cid = cid;
        this.sid = sid;
    }

    /**
     * 利用exercise创建exerciseVersion
     * @param exercise
     */
    public ExerciseVersion(Exercise exercise){
        this.accumTime = exercise.getAccumTime();
        this.breakpoints = exercise.getBreakpoints();
        this.watchpoints = exercise.getWatchpoints();
        this.className = exercise.getClassName();
        this.cmpCount = exercise.getCmpCount();
        this.cmpErrorCount = exercise.getCmpErrorCount();
        this.cmpRightCount = exercise.getCmpRightCount();
        this.runErrCount = exercise.getRunErrCount();
        this.runRightCount = exercise.getRunRightCount();
        this.comment = exercise.getComment();
        this.commentStatus = exercise.getCommentStatus();
        this.examCode = exercise.getExamCode();
        this.pid = exercise.getPid();
        this.cid = exercise.getCid();
        this.vid = exercise.getVid();
        this.pid = exercise.getPid();
        this.kind=exercise.getKind();
        this.content = exercise.getContent();
        this.firstPastCode = exercise.getFirstPastCode();
        this.score = exercise.getScore();
        this.firstPastTime = exercise.getFirstPastTime();
        this.enabled =exercise.getEnabled();
        this.qualityScore = exercise.getQualityScore();
        this.processScore = exercise.getProcessScore();
        this.lastPastCode = exercise.getLastPastCode();
        this.rightDataCount =exercise.getRightDataCount();
        this.errorDataCount = exercise.getErrorDataCount();
        this.errorOrder = exercise.getErrorOrder();
        this.exceptionCount = exercise.getExceptionCount();
        this.manualQualityScore = exercise.getManualQualityScore();
        this.manualProcessScore = exercise.getManualProcessScore();
        this.randomUpdateTime = exercise.getRandomUpdateTime();
        this.random = exercise.getRandom();
        this.exerciseStatus = exercise.getExerciseStatus();
        this.mostSimilarVersion = exercise.getMostSimilarVersion();
        this.maximumSimilarity = exercise.getMaximumSimilarity();






    }



}
