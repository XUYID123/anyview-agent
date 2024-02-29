package com.anyview.exam.service.Impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.exam.service.ExcelService;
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

    @Override
    public ResultDto getExcelByDoAlready() {

        return null;
    }




    @Override
    @PostConstruct
    protected void setBaseDao() {

    }
}
