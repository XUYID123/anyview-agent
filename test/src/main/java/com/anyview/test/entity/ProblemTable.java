package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author 23217
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("problemtable")
public class ProblemTable {
    @TableId(value = "PID", type = IdType.AUTO)
    private Long pid;
    @TableField("PName")
    private String problemName;
    @TableField("chapter")
    private Integer chapter;
    @TableField("language")
    private Integer language;
    private Integer publicLevel;
    @TableField("Degree")
    private Integer degree;
    @TableField("Kind")
    private Integer kind;
    @TableField("PMemo")
    private String problemMemo;
    @TableField("LID")
    private Integer lid;
    @TableField("PContent")
    private String problemContent;
    @TableLogic(value = "Enabled")
    private Integer enabled;
    @TableField("subject")
    private String subject;
    @TableField("std_answer")
    private String standardAnswer;
    @TableField("stu_answer")
    private String studentAnswer;
    @TableField("CreatePersonId")
    private Long createPersonId;
    @TableField("CreatePersonRoleId")
    private Integer createPersonRoleId;
    @TableField("CreateTime")
    private Date createTime;
    @TableField("UpdateTime")
    private Date updateTime;
    @TableField("UpdatePersonId")
    private Long updatePersonId;
    @TableField("UpdatePersonRoleId")
    private Integer updatePersonRoleId;
    @TableField("IsRecursion")
    private Integer isRecursion;
}
