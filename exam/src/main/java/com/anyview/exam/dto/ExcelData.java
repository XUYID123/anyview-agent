package com.anyview.exam.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author: lintao
 * @date: 2024/3/2 15:40
 * @description:
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExcelData {

    @TableLogic(value = "1",delval = "0")
    private Integer enable;

    private String username;
    // VName
    private String schemeName;

    // Vid
    private Integer vid;

    // sid
    private Integer studentId;

    // className
    private String className;

    // studentName
    private String studentName;

    // cid
    private  Integer classId;

    //通过的题目数量
    private Integer passNum;

    //总题目数
    private Integer totalNum;

    private double score;




}
