package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 存储学生每个练习的总分数，以及其他相关数据
 * @author Makonike
 * @date 2022-01-19 0:22
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeExerciseScore extends MultiRoleControllable {

    private Long id;

    /** 学生id **/
    private Long studentId;

    /** 练习id **/
    private Long practiceId;

    /** 该练习所得总分 **/
    private Integer score;

    /** 提交次数 **/
    private Integer submitNumber;

    /** 最后一次提交时间 **/
    private Date submitTime;

    /** 是否为缺交：0-缺交 1-非缺交 **/
    private Integer isSubmit;

    public PracticeExerciseScore(Long studentId, Long practiceId, Integer score, Integer submitNumber, Integer isSubmit) {
        this.studentId = studentId;
        this.practiceId = practiceId;
        this.score = score;
        this.submitNumber = submitNumber;
        this.isSubmit = isSubmit;
    }


    public PracticeExerciseScore(Long studentId, Long practiceId, Boolean autoInit ) {
        this.studentId = studentId;
        this.practiceId = practiceId;
        this.score = 0;
        this.submitNumber = 0;
        this.isSubmit = 0;
    }

}
