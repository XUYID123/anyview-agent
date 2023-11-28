package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 测验导出表格接受的参数
 * @author Makonike
 * @date 2022-02-15 22:37
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExamCorrectExcelDataDto {

    /** 测验id **/
    private Long epId;

    /** 本次测验需要导出记录的班级 **/
    private List<Long> classIds;



}
