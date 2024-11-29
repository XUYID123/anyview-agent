package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 23217
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("classtable")
public class Classtable {
    @TableId(value = "CID", type = IdType.AUTO)
    private Long cId;

    @TableField("Cname")
    private String className;

    @TableField("MID")
    private Long mId;

    @TableField("StartYear")
    private Integer startYear;

    @TableLogic(value = "Enabled")
    private Integer enabled;

    @TableField("CreateTime")
    private String createTime;

    @TableField("UpdateTime")
    private String updateTime;

    @TableField("CreatePersonId")
    private String createPersonId;


    @TableField("UpdatePersonId")
    private String updatePersonId;
}
