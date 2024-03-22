package com.anyview.exam.service.Impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.exam.dao.ExcelMapper;
import com.anyview.exam.dto.ExcelData;
import com.anyview.exam.service.ExcelService;
import com.anyview.exam.util.ExcelUtils;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * @author: lintao
 * @date: 2024/2/27 19:43
 * @description:
 */
@Service
public class ExcelServiceImpl extends BaseServiceImpl<Long, Exercise> implements ExcelService {


    @Resource
    private ExerciseDao exerciseDao;


    @Resource
    private ExcelMapper excelMapper;


    @Override
    public List<ExcelData> getExcelByDoAlready(List<Integer> vidList,Integer Tid) {
        List<ExcelData> schemeDataExcel = excelMapper.getSchemeDataExcelByDoAlready(vidList,Tid);

        return schemeDataExcel;
    }

    @Override
    public List<ExcelData> getExcelByScore(List<Integer> vidList, Integer Tid) {
        List<ExcelData> schemeDataExcel = excelMapper.getSchemeDataExcelByScore(vidList,Tid);
        return schemeDataExcel;
    }

    @Override
    public List<Integer> getVidListByCourseId(Integer courseId,String time ,Integer teacherId) {
        return excelMapper.getVidListByCourseId(courseId,time,teacherId);
    }


    @Override
    @PostConstruct
    protected void setBaseDao() {

    }
}
