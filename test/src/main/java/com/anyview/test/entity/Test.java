package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author suyiiyii
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("test_test")
public class Test {
    // id
    @TableId(type = IdType.AUTO)
    private Long id;

    // 考试名称
    private String name;

    // 创建者角色id
    private Long createPersonRoleId;

    // 创建者id
    private Long createPersonId;

    // 课程ID
    private Long courseId;

    // 测验题目表id（作业表ID）
    private Long vId;

    // 考试持续时间
    private Integer duration;

    // 考试开始时间（时间戳）
    private Long startTime;

    // 考试开始准备时间（时间戳）
    private Long prepareTime;

    // 类型 0手动 1自动
    private Integer kind;

    // 删除标记
    @TableLogic
    private Boolean deleted = false;

    // 更新时间
    private Long updateTime;

}
