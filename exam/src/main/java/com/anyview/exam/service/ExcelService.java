package com.anyview.exam.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.exam.dto.ExcelCidAndVidObject;
import com.anyview.exam.dto.ExcelData;
import com.anyview.service.BaseService;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * @author: lintao
 * @date: 2024/2/27 19:38
 * @description:
 */
public interface ExcelService extends BaseService<Long, Exercise> {

     void getExcelByDoAlready(Integer courseId,Integer tid,String time, HttpServletResponse response );

     List<ExcelData> getExcelByScore(List<Integer> vidList,Integer Tid);

     List<Integer> getVidListByCourseId(Integer courseId,String time,Integer teacherid);

}
