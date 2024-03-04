package com.anyview.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
public class Exercise implements AnyviewEntity {
    /**
     * 作业答案ID
     *
     */
    private Long eid;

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
     * 最后一次完成时间
     */
    private Date lastPastTime;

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

    //做题目的时候的ip地址
    private String ip;

    private int exceptionCount;


    public Exercise() {
        createTime = new Date();
    }

    public Exercise(Long vid,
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





}
