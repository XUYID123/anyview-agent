package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author Makonike
 * @date 2022-05-01 19:46
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabScore implements AnyviewEntity {

    private Long id;

    private Long studentId;

    /** 对应的学生实验exercise id **/
    private Long labExerciseId;

    /** 练习题总分 **/
    private Integer practiceScore;

    /** 编程题分 **/
    private Integer score;

    /** 练习题总的提交次数 **/
    private Integer submitNumber;

    /** 练习题最后的提交时间 **/
    private Date submitTime;

    private Integer enabled;

    private Long updatePersonId;

    private Integer updatePersonRoleId;

    private Date updateTime;

    private Long createPersonId;

    private Integer createPersonRoleId;

    private Date createTime;

    /**
     * 初始化
     * @param labExerciseId 实验题答案id
     * @param studentId     学生id
     */
    public void init(Long labExerciseId, Long studentId) {
        this.setScore(0);
        this.setLabExerciseId(labExerciseId);
        this.setStudentId(studentId);
        this.setScore(0);
        this.setPracticeScore(0);
        this.setSubmitNumber(0);
        this.setUpdatePersonId(1L);
        this.setUpdateTime(new Date());
        this.setCreatePersonId(1L);
        this.setCreateTime(new Date());
        // 初始化修改人默认设为超管
        this.setUpdatePersonRoleId(-1);
        this.setCreatePersonRoleId(-1);
    }

}
