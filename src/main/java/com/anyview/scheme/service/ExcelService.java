package com.anyview.scheme.service;

import com.anyview.scheme.config.ExcelListener;

import java.io.InputStream;


public interface ExcelService {

    /**
     * 获取excel各个sheet中的数据
     * @param excel文件输入流
     * @param excelListener
     */
    void excelImport (InputStream inputStream, ExcelListener excelListener,int number);


    /**
     * 获取excel的sheet页数
     * @param inputStream
     * @param excelListener
     */
    void getSheetNumber(InputStream inputStream, ExcelListener excelListener);


}
