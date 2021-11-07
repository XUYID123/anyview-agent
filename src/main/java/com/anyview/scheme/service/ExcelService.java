package com.anyview.scheme.service;

import com.anyview.scheme.config.ExcelListener;

import java.io.InputStream;


public interface ExcelService {

    /**
     * 获取excel中的数据
     * @param excel文件输入流
     * @param excelListener
     */
    void excelImport (InputStream inputStream, ExcelListener excelListener,int number);


    void getSheetNumber(InputStream inputStream, ExcelListener excelListener);
}
