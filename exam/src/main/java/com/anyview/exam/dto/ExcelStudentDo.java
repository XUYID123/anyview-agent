package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * @author: lintao
 * @date: 2024/3/2 18:16
 * @description:
 */

@Data
@AllArgsConstructor
public class ExcelStudentDo {

    private Integer studentId;
  //  private String  schemeName;
    private Integer doNum;
    private Integer vid;
    public  ExcelStudentDo(){
        this.doNum=0;
    }

}
