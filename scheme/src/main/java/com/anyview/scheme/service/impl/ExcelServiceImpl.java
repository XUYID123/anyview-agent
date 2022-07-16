package com.anyview.scheme.service.impl;

import com.alibaba.excel.EasyExcel;
import com.anyview.entity.Visualization;
import com.anyview.scheme.config.ExcelListener;
import com.anyview.scheme.service.ExcelService;
import org.springframework.stereotype.Service;

import java.io.InputStream;

@Service
public class ExcelServiceImpl implements ExcelService {
    @Override
    public void excelImport(InputStream inputStream, ExcelListener excelListener,int number) {
        EasyExcel.read(inputStream, Visualization.class,excelListener).sheet(number).doRead();
    }

    @Override
    public void getSheetNumber(InputStream inputStream, ExcelListener excelListener) {
        EasyExcel.read(inputStream,Visualization.class,excelListener).doReadAll();
    }
}
