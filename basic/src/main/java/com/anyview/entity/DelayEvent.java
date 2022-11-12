package com.anyview.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Makonike
 * @date 2022-11-11 21:14
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("delay_event")
public class DelayEvent {

    @TableId(type = IdType.AUTO, value = "id")
    private Long id;

    /** 时间戳 **/
    @TableField(value = "score")
    private Long score;

    /** 延期事件类型 **/
    @TableField(value = "type")
    private Integer type;

    /** 事件主体 **/
    @TableField(value = "member")
    private String member;
}
