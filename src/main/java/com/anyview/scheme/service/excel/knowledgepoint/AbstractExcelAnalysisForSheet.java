package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelReader;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelDataConvertException;
import com.alibaba.excel.read.metadata.ReadSheet;
import com.anyview.scheme.exception.ImportantErrorException;
import com.anyview.scheme.service.excel.questionBank.AnalysisEventListenerAdapter;

import java.util.*;

/**
 * excel分析抽象类
 * @author dada fzw
 * @date 2021/7/15-20:04
 */
public abstract class AbstractExcelAnalysisForSheet<T, DTO extends T> {

    protected final String sheetName;
    protected final Integer headColLength;
    /** 要更新的数据条数 */
    protected int updateNum;
    /** 插入的数据条数 */
    protected int saveNum;
    private final Class<DTO> receiverClass;
    /** 读取的所有数据 */
    protected List<T> data;

    public AbstractExcelAnalysisForSheet(String sheetName, Integer headColLength, Class<DTO> receiverClass) {
        this.sheetName = sheetName;
        this.headColLength = headColLength;
        this.receiverClass = receiverClass;
        data = new LinkedList<>();
    }


    protected void doWhenInvoke(DTO dot, AnalysisContext context) {

    }

    /**
     * 读取完数据以后进行的操作
     */
    protected void doAfterAllAnalysed(AnalysisContext context) {

    }

    protected List<T> listLastHad() {
        return Collections.emptyList();
    }

    protected void onException(Exception exception, AnalysisContext context) throws Exception {
        if (exception instanceof ExcelDataConvertException) {
            String message = String.format("sheet[%s]第%d行数据转换异常，请检查",sheetName,context.readRowHolder().getRowIndex());
            throw new ImportantErrorException(message);
        } else {
            throw exception;
        }
    }


    private ReadSheet getSheetReader() {
        return EasyExcel.readSheet(sheetName).head(receiverClass).registerReadListener(new AnalysisEventListenerAdapter<DTO>() {
            @Override
            public void invoke(DTO dto, AnalysisContext context) {
                //处理获取到的数据
                doWhenInvoke(dto, context);
                data.add(dto);
            }

            @Override
            public void onException(Exception exception, AnalysisContext context) throws Exception {
                AbstractExcelAnalysisForSheet.this.onException(exception, context);
            }

            @Override
            public void doAfterAllAnalysed(AnalysisContext analysisContext) {
                AbstractExcelAnalysisForSheet.this.doAfterAllAnalysed(analysisContext);
            }
        }).headRowNumber(headColLength).build();
    }

    public final void read(ExcelReader excelReader) {
        ReadSheet readSheet = getSheetReader();
        excelReader.read(readSheet);
    }

    public List<T> getData() {
        return data;
    }

    public Integer getUpdateNum() {
        return updateNum;
    }

    public Integer getSaveNum() {
        return saveNum;
    }
}

