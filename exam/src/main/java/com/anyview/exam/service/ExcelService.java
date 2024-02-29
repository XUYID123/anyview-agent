package com.anyview.exam.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.service.BaseService;

/**
 * @author: lintao
 * @date: 2024/2/27 19:38
 * @description:
 */
public interface ExcelService extends BaseService<Long, Exercise> {

     ResultDto getExcelByDoAlready();

}
