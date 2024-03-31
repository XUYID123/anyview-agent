package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author: lintao
 * @date: 2024/3/29 14:34
 * @description:
 */
@AllArgsConstructor
@Data
public class ExcelStudent {
    private String name;  //姓名
    private Integer studentId; //sid

    private String userName; //学号
    private Integer vid;     //
    private Integer doNum;   //
    private double sumScore;   //


    private List<Integer> vidList;
    private List<Integer> doNumList;
    private List<Double> scoreList;

    public ExcelStudent(){
        this.sumScore =0;
        this.doNum=0;
    }


}
