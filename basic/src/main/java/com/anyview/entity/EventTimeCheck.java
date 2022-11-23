package com.anyview.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 延时设定
 * @author Makonike
 * @date 2022-11-12 14:02
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "time_check_event")
public class EventTimeCheck {

    @TableId(type = IdType.AUTO, value = "id")
    private Long id;

    @TableField(value = "member")
    private String member;

    /** 时间戳-学生答案id **/
    @TableField(value = "event")
    private String event;

    @TableField(value = "type")
    private Integer type;

}