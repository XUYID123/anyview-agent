package com.anyview.exercise.dto;

import com.anyview.entity.CourseDesignScore;
import com.anyview.entity.LabScore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * @author ou`zi`ming
 * @date 2023年11月26日20时
 * discription
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StuCourseDesignScore {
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


    /** 总分数 */
    private Float totalScore = 0F;
    /** 质量分 */
    private Float qualityScore = 0F;
    /** 过程分 */
    private Float processScore = 0F;
    /** 课程设计题状态 status 1为已提交，2为已批改*/
    /** 是否提交 */
    private List<Integer> isSubmit;
    /** 是否批改 */
    private List<Integer> isCorrect;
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

    /** 是否可修改 0-否 1-是  */
    private int qualityReadOnly = 1;
    /** 是否可修改 0-否 1-是  */
    private int processReadOnly = 1;
    /** 实时计算的平均分：所有课程设计题分数综合/完成题数 **/
    private Float averageScore = 0F;
    /** 课程设计题分数 **/
    private List<Integer> questionTotalScore;
    /** 学生得分 **/
    private List<Float> stuScore;
}
