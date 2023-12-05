package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.poi.ss.formula.functions.T;

import java.util.List;

/**
 * @author: lintao
 * @date: 2023/12/5 15:29
 * @description:
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class  VisualResult<T> {

    private Integer totalPass;
    private Integer totalNoPass;

    private List<T> listDto;

}
