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

    private Long examId;
    private String examName;
    private Long totalPassProblem;
    private Long totalNoPassProblem;
    private Long totalPassPeople;
    private Long totalNoPassPeople;
    /**
     * 作业表id
     */
    private Long vId;
    /**
     * 班级id
     *
     */
    private List<Long> classIds;

    /**
     * 班级名字
     */
    private List<String> classNames;

    private List<T> listDto;

}
