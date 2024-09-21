package com.anyview.exam.service;

import com.anyview.dto.ExamIP;

import java.util.List;

/**
 * @author: lintao
 * @date: 2024/9/21 12:05
 * @description:
 */
public interface ExamIPService {

    Boolean saveOrUpdate(ExamIP examIP);


    List<ExamIP> selectAll();

    List<ExamIP> selectInSids(List<Long> sidList);


}
