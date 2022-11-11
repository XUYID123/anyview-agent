package com.anyview.entity;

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
public class DelayEvent {

    private Long id;

    /** 时间戳 **/
    private Long score;

    /** 延期事件类型 **/
    private Integer type;

    /** 事件主体 **/
    private String member;
}
