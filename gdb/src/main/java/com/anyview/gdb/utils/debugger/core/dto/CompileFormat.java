package com.anyview.gdb.utils.debugger.core.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompileFormat {



    // 后面需删除该属性
    private QuestionRes questionRes;

    /**
     * 题目名称
     */
    private String questionFullName;
    /**
     * 题目id
     */
    private Integer eID;
    /**
     * 学生代码
     */
    private String stuCode;
    /**
     * 是否为教师
     */
    private Boolean isTeacher;
    /**
     * 题目最后更新时间
     */

    private Date questionLastUpdated;
    /**
     * 题目内容
     */
    private String content;


    /**
     * 是否是调试的compile操作
     */

    private Boolean isDebug;


}
