package com.anyview.dto;

import com.anyview.entity.Practice;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 学生获取练习列表封装参数
 * @author Makonike
 * @date 2022-03-05 16:34
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StudentPracticeListDto {

    /** 对应练习 **/
    private Practice practice;

    /** 总分 **/
    private Integer pointSum;

    /** 学生总分 **/
    private Integer studentPoint;

    /** 是否提交 **/
    private Integer isSubmit;

    /** 完成题数 **/
    private Integer completeNum;
}
