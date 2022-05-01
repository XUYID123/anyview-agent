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
public class LabScore {

    private Long labScoreId;

    private Long studentId;

    /** 对应的学生实验exercise id **/
    private Long labExerciseId;

    /** 练习题总分 **/
    private Integer practiceScore;

    /** 总分 **/
    private Integer score;

    /** 练习题总的提交次数 **/
    private Integer submitNumber;

    /** 练习题最后的提交时间 **/
    private Date submitTime;

    /** 是否全部完成 **/
    private Integer isAccepted;

    /** 是否全部已经批改 **/
    private Integer isCorrectAll;

    private Integer enabled;

    private Long updatePersonId;

    private Integer updatePersonRoleId;

    private Date updateTime;

    private Long createPersonId;

    private Integer createPersonRoleId;

    private Date createTime;

}
