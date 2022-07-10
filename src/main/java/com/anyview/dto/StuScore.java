package com.anyview.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 学生做题情况dto
 *      其中有些给出了默认值0
 *      因为在数据库中有些数据为null，参与运算或者判断会报空指针异常
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StuScore {
    /* 学生ID */
    private Long sid;
    /* 作业表ID */
    private Long vid;
    /* 班级ID */
    private Long cid;
    /* 课程ID */
    private Long courseId;
    /* 班级名称 */
    private String className;
    /* 学号 */
    private String username;
    /* 名字 */
    private String name;
    /* 性别 */
    private String sex;
    /* 课程名 */
    private String courseName;
    /* 作业表名 */
    private String tableName;
    /* 编译正确次数 */
    private Integer compRightCount = 0;
    /* 编译错误次数 */
    private Integer compErrorCount = 0;
    /* 运行正确次数 */
    private Integer runRightCount = 0;
    /* 运行错误次数 */
    private Integer runErrorCount = 0;
    /* 分数 */
    private Float score = 0F;
    /* 质量分 */
    private Float qualityScore = 0F;
    /* 过程分 */
    private Float processScore = 0F;
    /* 已完成题数 eg:19/25 */
    private String passNum;

    /**
     * 通过的题数    --方便排序
     */
    private Integer passNumInt;
    /**
     * 总的题数      --方便排序
     */
    private Integer allNumInt;

    /* 开始时间 */
    private Date startTime;
    /* 通过时间 */
    private Date passTime;
    /* 在线时长：秒*/
    private Long totalTime = 0L;
    /* 上次登录时间 */
    private Date lastLoginTime;
    /* 登录IP */
    private String LogIPAndIP;
    /* 章节完成情况 格式：章-14/16 */
    private List<String> chapters;
    /* 是否可修改 0-否 1-是  */
    private int qualityReadOnly = 1;
    /* 是否可修改 0-否 1-是  */
    private int processReadOnly = 1;

    /**
     * 编程分
     */
    private Float programScore;

    /**
     * 练习分
     */
    private Float practiceScore;

    public StuScore(Long sid, Long vid, Long cid, String className, String username, String name, String sex, Float score, Float qualityScore, Float processScore, String passNum, Long totalTime, Integer compRightCount, Integer compErrorCount, Integer runRightCount, Integer runErrorCount, List<String> chapters, int qualityReadOnly, int processReadOnly) {
        this.sid = sid;
        this.vid = vid;
        this.cid = cid;
        this.className = className;
        this.username = username;
        this.name = name;
        this.sex = sex;
        this.compRightCount = compRightCount;
        this.compErrorCount = compErrorCount;
        this.runRightCount = runRightCount;
        this.runErrorCount = runErrorCount;
        this.score = score;
        this.qualityScore = qualityScore;
        this.processScore = processScore;
        this.passNum = passNum;
        this.totalTime = totalTime;
        this.chapters = chapters;
        this.qualityReadOnly = qualityReadOnly;
        this.processReadOnly = processReadOnly;
    }
}
