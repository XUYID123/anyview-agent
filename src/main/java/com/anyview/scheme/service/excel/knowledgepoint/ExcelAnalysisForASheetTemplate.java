package com.anyview.scheme.service.excel.knowledgepoint;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelReader;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.alibaba.excel.exception.ExcelDataConvertException;
import com.alibaba.excel.read.metadata.ReadSheet;
import com.anyview.scheme.exception.ImportantErrorException;
import com.anyview.scheme.util.questionBank.AnalysisEventListenerAdapter;

import java.util.*;

/**
 * @author dada
 * @date 2021/7/15-20:04
 */
public abstract class ExcelAnalysisForASheetTemplate<T,DTO> {

    protected final String sheetName;
    protected final Integer headColLength;
    protected int updateNum;
    protected int saveNum;
    private final Class<DTO> receiverClass;

    protected List<T> data;
    public ExcelAnalysisForASheetTemplate(String sheetName, Integer headColLength, Class<DTO> receiverClass) {
        this.sheetName = sheetName;
        this.headColLength = headColLength;
        this.receiverClass = receiverClass;
        data = new LinkedList<>();
    }

    protected abstract T transform(DTO receiver);

    protected void doWhenInvoke(T t, AnalysisContext context) {

    }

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

    public final ReadSheet getSheetReader() {
        return EasyExcel.readSheet(sheetName).head(receiverClass).registerReadListener(new AnalysisEventListenerAdapter<DTO>() {
            @Override
            public void invoke(DTO dto, AnalysisContext context) {
                T instance = transform(dto);
                doWhenInvoke(instance,context);
                data.add(instance);
            }

            @Override
            public void onException(Exception exception, AnalysisContext context) throws Exception {
                ExcelAnalysisForASheetTemplate.this.onException(exception, context);
            }

            @Override
            public void doAfterAllAnalysed(AnalysisContext analysisContext) {
                ExcelAnalysisForASheetTemplate.this.doAfterAllAnalysed(analysisContext);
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

