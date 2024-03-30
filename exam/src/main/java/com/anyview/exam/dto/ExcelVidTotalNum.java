package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author: lintao
 * @date: 2024/3/29 14:12
 * @description:
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class ExcelVidTotalNum {
    private Integer vid;
    private Integer totalNum;
    private String schemeName;
}
