package com.anyview.exam.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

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

    //学号
    private String username;
    // VName
    private String schemeName;

    // Vid and doNum
    private List<ExcelStudentDo> ExcelStudentDo;

    // sid
    private Integer studentId;

    // className
    private String className;

    // studentName
    private String studentName;

    // cid
    private  Integer classId;

    private  Integer passNum;
    private  Integer totalNum;
    private  Integer vid;

    private double score;


    public  ExcelData(ExcelStudent excelStudent, List<ExcelStudentDo> excelStudentDo){
        this.ExcelStudentDo = excelStudentDo;
        this.studentId = excelStudent.getStudentId();
        this.studentName = excelStudent.getName();
        this.username = excelStudent.getUserName();

    }


}
