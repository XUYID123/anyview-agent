package com.anyview.exam.service;

import com.anyview.entity.Exercise;
import com.anyview.service.BaseService;

import javax.servlet.http.HttpServletResponse;

/**
 * @author: lintao
 * @date: 2024/2/27 19:38
 * @description:
 */
public interface ExcelService extends BaseService<Long, Exercise> {

     void getExcelByDoAlready(Integer courseId,Integer tid,String time, HttpServletResponse response );

     void getExcelByScore(Integer courseId, Integer tid, String time, HttpServletResponse response);


}
