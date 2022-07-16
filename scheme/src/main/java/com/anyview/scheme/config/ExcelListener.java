package com.anyview.scheme.config;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.anyview.entity.Visualization;

import java.util.ArrayList;
import java.util.List;

public class ExcelListener extends AnalysisEventListener<Visualization> {

       private List<Visualization> datas=new ArrayList<>();

       private  int  sheetNumber = 0;

    @Override
    public void invoke(Visualization visual, AnalysisContext analysisContext) {
        datas.add(visual);
    }

    public  List<Visualization> getDatas(){
        return  datas;
    }

    public  int getNumber(){return sheetNumber;}

    @Override
    public void doAfterAllAnalysed(AnalysisContext analysisContext) {
        sheetNumber++;
}
}
