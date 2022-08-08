package com.anyview.exercise.dto;

import com.anyview.entity.LabQuestion;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 对应作业表批改页面的数据
 * @author Makonike
 * @date 2022-08-07 14:04
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabSchemeCorrectDisplayDto {

    /** 题目id **/
    private Long questionId;

    /** 题目编号 **/
    private String questionName;

    /** 题目简介 **/
    private String remark;

    /** 题目难度 **/
    private Integer difficulty;

    /** 该题具体信息 **/
    private LabQuestion labQuestion;

    /** 通过人数-编程题 **/
    private Integer passNum;

    /** 已完成人数-其中练习题完成就算该实验题完成 **/
    private Integer praPassNum;

///    /** 已完成同学,存在没人完成 因此需要初始值避免前端值为空 **/
//    /** 平均编译正确次数 **/
//    private Float compRightAvg = 0f;
//
//    /** 平均编译错误次数 **/
//    private Float compErrorAvg= 0f;
//
//    /** 平均运行正确次数 **/
//    private Float runRightAvg= 0f;
//
//    /** 平均运行错误次数 **/
//    private Float runErrorAvg = 0f;
//
//    /** 平均做题时长（秒） **/
//    private Long accumTimeAvg = 0L;

    /**
     * 对应的每题的完成人数，这个需要取合集
     * 不存在的置空（-1），存在的就有数
     * <"预习题1", 2> 代表预习题1有2个人完成
     **/
    private Map<String, Integer> practiceFinishNum;

    /**
     * 对应题目的id，每个实验题题目是不同的
     * <"预习题1", 2> 代表预习题1的id是2
     */
    private Map<String, Long> practiceIds;

}
