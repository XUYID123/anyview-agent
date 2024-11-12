package com.anyview.gdb.utils.debugger.core.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @program: 0717
 * @description: 运行消息格式
 * @author: Mr.Chen
 * @create: 2019-07-20 14:49
 **/
@NoArgsConstructor
@Data
@AllArgsConstructor
public class RunFormat{
    /**
     * 章节目录
     */
    private String questionFullName;
    /**
     * 作业ID
     */
    private Integer eID;
    private Boolean isTeacher;
    private String stuCode;
    /**
     * 题目内容
     */
    private String content;
    /**
     * 题目类型
     */
    private Integer kind;

    // 考试id
    private Integer testId;

    public RunFormat(String questionFullName, Integer eID) {
        this.questionFullName=questionFullName;
        this.eID=eID;
    }
}
