package com.anyview.dto;

import com.anyview.entity.LabScore;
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
public class StuLabScore {
    /** 学生ID */
    private Long sid;

    /** 班级ID */
    private Long cid;

    /** 班级名称 */
    private String className;
    /** 学号 */
    private String username;
    /** 名字 */
    private String name;
    /** 性别 */
    private String sex;

    /** 编译正确次数 */
    private Integer compRightCount = 0;
    /** 编译错误次数 */
    private Integer compErrorCount = 0;
    /** 运行正确次数 */
    private Integer runRightCount = 0;
    /** 运行错误次数 */
    private Integer runErrorCount = 0;
    /** 分数 */
    private Float score = 0F;
    /** 质量分 */
    private Float qualityScore = 0F;
    /** 过程分 */
    private Float processScore = 0F;
    /** 已完成题数 eg:19/25 */
    private String passNum;

    /** 通过的题数 **/
    private Integer passNumInt;

    /** 开始时间 */
    private Date startTime;
    /** 通过时间 */
    private Date passTime;
    /** 在线时长：秒*/
    private Long totalTime = 0L;
    /** 上次登录时间 */
    private Date lastLoginTime;
    /** 登录IP */
    private String LogIPAndIP;
    /** 题目(练习题)完成情况 n */
    private List<Integer> questions;
    /** 是否可修改 0-否 1-是  */
    private int qualityReadOnly = 1;
    /** 是否可修改 0-否 1-是  */
    private int processReadOnly = 1;
    /** 实时计算的总分：所有实验题分数综合/完成题数 **/
    private Float totalScore = 0F;

    /** 编程分-编程题相关 **/
    private Float programScore;

    /** 作业分-编程题相关 **/
    private Float practiceScore;

    /** 实验总分统计 **/
    private List<LabScore> labScore;

    /** 已批改数量 **/
    private List<Integer> correctNum;
}
