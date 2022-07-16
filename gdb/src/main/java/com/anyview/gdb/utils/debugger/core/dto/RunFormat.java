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
public class RunFormat {
    private String questionFullName;    //章节目录
    private Integer eID;                //作业ID
    private Boolean isTeacher;
    private String stuCode;
    private String content;            //题目内容

    public RunFormat(String questionFullName, Integer eID) {
        this.questionFullName=questionFullName;
        this.eID=eID;
    }
}
