package com.anyview.exercise.entity;

import com.anyview.entity.AnyviewEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("exercise_complexity")
public class ExerciseComplexity implements AnyviewEntity {

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 学生练习id
     */
    @TableField(value = "eid")
    private Long eid;

    /**
     * 学生id
     */
    @TableField(value = "sid")
    private Long sid;

    /**
     * 班级id
     */
    @TableField(value = "cid")
    private Long cid;

    /**
     * 作业表id
     */
    @TableField(value = "vid")
    private Long vid;

    /**
     * 题目id
     */
    @TableField(value = "pid")
    private Long pid;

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
