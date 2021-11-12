package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.exception.ExcelAnalysisException;
import org.apache.commons.collections4.map.LinkedMap;
import org.apache.commons.lang3.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * sheet错误信息报错的工具
 * 分析是否重复或者无值
 * @author nbzw
 * @date 2021-10-03 14:52
 */
public class RepeatAndNoValueErrorMessageUtil {

    /** 存储数据的map，String存储数据，Index存储索引 */
    private Map<String, Integer> dataMap = new LinkedMap<>();
    /** 数据所在列 */
    private Integer rowIndex;
    private String sheetName;
    private String propertyName;

    public RepeatAndNoValueErrorMessageUtil(String sheetName, String propertyName, Integer dataNum) {
        this.rowIndex = dataNum;
        this.propertyName = propertyName;
        this.sheetName = sheetName;
    }

    /**
     * 判断是否重复，有重复则报错
     */
    public void noRepeat(String newData) {
        //如果没有数据则插入
        if (dataMap.containsKey(newData)) {
            String message = String.format("sheet[%s]第%d行与第%d的%s相同，请检查",
                    sheetName, rowIndex, dataMap.get(newData), propertyName);
            throw new ExcelAnalysisException(message);
        }
    }

    /**
     * 判断数据是否为空，为空则报错
     */
    public void noNull(String newData) {
        if (StringUtils.isEmpty(newData)) {
            String message = String.format("sheet[%s]第%d行的number为空，请检查",
                    sheetName,rowIndex);
            throw new ExcelAnalysisException(message);
        }
    }

    /**
     * 分析是否为空，且不重复的工具，则插入的工具
     */
    public void add(String newData){
        dataMap.put(newData, rowIndex);
        rowIndex++;
    }

    public void add(String newData, Integer rowIndex){
        dataMap.put(newData, rowIndex);
        this.rowIndex = rowIndex + 1;
    }

    /**
     * 获取当前的行数
     */
    public Integer getCurrentRow(){
        return rowIndex - 1;
    }
}
