package com.anyview.dto;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Date;

/**
 * 学生测验状态/做题状态dto
 * @author Makonike
 * @date 2021-12-06 14:25
 **/
@Data
@AllArgsConstructor
public class StudentExamStatus {

    /** 学生id */
    private Long userId;

    /** 角色id */
    private Long roleId;

    /** 类型：404-学生测验状态 || 405-学生做题状态 */
    private Integer type;

    /** 该题id */
    private Long exerciseId;

    /**
     * 学生测验状态
     * 0-缺考
     * 1-离线
     * 2-进行中
     * 3-已提交
     */
    private Integer studentExamStatus;

    /**
     * 题目状态
     * 0-未开始
     * 1-进行中
     * 2-已通过
     */
    private Integer exerciseStatus;

    /** 记录时间 */
    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    private Date recordTime;

    public StudentExamStatus() {
        recordTime = new Date();
    }

    public StudentExamStatus(Long userId, Long roleId, Integer type) {
        this();
        this.userId = userId;
        this.roleId = roleId;
        this.type = type;
    }

    public StudentExamStatus(Long userId, Long roleId, Integer type, Long exerciseId, Integer exerciseStatus) {
        this();
        this.userId = userId;
        this.roleId = roleId;
        this.type = type;
        this.exerciseId = exerciseId;
        this.exerciseStatus = exerciseStatus;
    }

    public StudentExamStatus(Long userId, Long roleId, Integer type, Integer studentExamStatus) {
        this();
        this.userId = userId;
        this.roleId = roleId;
        this.type = type;
        this.studentExamStatus = studentExamStatus;
    }

}
