package com.anyview.scheme.service.excel.knowledgepoint.analysis;

import com.alibaba.excel.exception.ExcelAnalysisException;

import java.util.HashMap;
import java.util.Map;

/**
 * sheet错误信息报错的工具
 * 分析是否重复或者无值
 * @author fzw
 * @date 2021-10-03 14:52
 */
public class AnalysisDataUtil<T> {

    /** 存储数据的map，String存储数据，Index存储索引 */
    private Map<String, Integer> dataMap = new HashMap<>();
    /** 数据所在列 */
    private Integer rowIndex;
    private String sheetName;
    private String propertyName;
    /** 用来判定是否使用马上报错的形式 */
    private boolean isException = false;
    /** 用于存储出错信息 */
    private StringBuilder repeatMessage = new StringBuilder();
    private StringBuilder nullMessage = new StringBuilder();
    private StringBuilder formatMessage = new StringBuilder();


    public AnalysisDataUtil(String sheetName, String propertyName, Integer dataNum) {
        this.rowIndex = dataNum;
        this.propertyName = propertyName;
        this.sheetName = sheetName;
    }

    /**
     * 判断是否重复
     */
    public void noRepeat(T newData) {
        if (newData != null && dataMap.containsKey(newData.toString())) {
            String exceptionMessage = String.format("sheet[%s]第%d行与第%d的[%s]相同\n",
                    sheetName, rowIndex, dataMap.get(newData.toString()), propertyName);
            if (isException){
                throw new ExcelAnalysisException(exceptionMessage);
            } else {
                repeatMessage.append(exceptionMessage);
            }
        }
    }

    /**
     * 使用正则匹配里判断格式
     */
    public void analysisFormat(String newData,String regular) {
        boolean flag = newData.matches(regular);
        if (!flag) {
            String exceptionMessage = String.format("sheet[%s]第%d行的[%s]格式不对\n",
                    sheetName, rowIndex, propertyName);
            if (isException) {
                throw new ExcelAnalysisException(exceptionMessage);
            } else {
                formatMessage.append(exceptionMessage);
            }
        }
    }

    /**
     * 判断数据是否为空，为空则报错
     */
    public void noNull(T newData) {
        if (newData == null || "".equals(newData)) {
            String exceptionMessage = String.format("sheet[%s]第%d行的[%s]为空\n",
                    sheetName, rowIndex, propertyName);
            if (isException){
                throw new ExcelAnalysisException(exceptionMessage);
            } else {
                nullMessage.append(exceptionMessage);
            }
        }
    }

    /**
     * 用来添加用来判断是否为空的数据
     */
    public void add(T newData){
        if (newData != null && !"".equals(newData)){
            dataMap.put(newData.toString(), rowIndex);
        }
        rowIndex++;
    }

    public void add(String newData, Integer rowIndex){
        if (newData != null && !"".equals(newData)) {
            dataMap.put(newData, rowIndex);
        }
        this.rowIndex = rowIndex + 1;
    }

    /**
     * 不为空，且不重复，且把newData添加到检验数据中
     */
    public void simpleTestAndAdd(T newData) {
        noNull(newData);
        noRepeat(newData);
        add(newData);
    }

    /**
     * 不为空，且把newData添加到检验数据中
     */
    public void noNullAndAdd(T newData) {
        noNull(newData);
        add(newData);
    }

    /**
     * 获取当前的行数
     */
    public Integer getCurrentRow(){
        return rowIndex - 1;
    }

    public void setIsException(boolean isException){
        this.isException = isException;
    }

    public boolean getIsException() {
        return isException;
    }

    public String noRepeatMessage() {
        return repeatMessage.toString();
    }

    public String noNullMessage() {
        return nullMessage.toString();
    }

    public String errorFormatMessage() {
        return formatMessage.toString();
    }

    public String formatMessage() {
        return formatMessage.toString();
    }
    /** 获取分析结果的信息 */
    public String getMessage() {
        return repeatMessage.append(nullMessage).append(formatMessage).toString();
    }

    /** 判断是否有问题 */
    public boolean isNoProblem () {
        return "".equals(noNullMessage()) && "".equals(noRepeatMessage()) && "".equals(errorFormatMessage());
    }
}
