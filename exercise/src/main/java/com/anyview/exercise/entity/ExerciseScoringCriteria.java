package com.anyview.exercise.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExerciseScoringCriteria {

    /**
        作业答案ID
     */
    private Long eid;

    /**
     * 题目ID
     */
    private Long pid;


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
     * 完成情况
     */
    private Integer exerciseStatus;


    /**
     * 完成题目所花时间（秒）
     */
    private Long accumTime = 0L;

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


    /**
     * 质量分自动评分：0/null自动，1手动
     */
    private Integer manualQualityScore;

    /** 过程分分自动评分：0/null自动，1手动 **/
    private Integer manualProcessScore;


    /**
     * 圈复杂度
     */
    @TableField(value = "cyclomatic_complexity")
    private double cyclomaticComplexity;

    /**
     * 数据结构复杂度
     */
    @TableField(value = "data_structure_complexity")
    private double dataStructureComplexity;

    /**
     * 扇入扇出复杂度
     */
    @TableField(value = "fanin_fanout_complexity")
    private double faninFanoutComplexity;

    /**
     * 程序长度复杂度
     */
    @TableField(value = "halstead_complexity")
    private double halsteadComplexity;

    /**
     * 嵌套复杂度
     */
    @TableField(value = "nested_complexity")
    private double nestedComplexity;

    /**
     * 时间复杂度
     */
    @TableField(value = "time_complexity")
    private double timeComplexity;

    /**
     * 空间复杂度
     */
    @TableField(value = "space_complexity")
    private double spaceComplexity;



}
