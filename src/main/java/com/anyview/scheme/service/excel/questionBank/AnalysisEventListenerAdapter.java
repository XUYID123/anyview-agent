package com.anyview.scheme.service.excel.questionBank;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;

/**
 * 为减少新构建匿名类的时所创建的类
 * @author dada
 * @date 2020/11/8-16:34
 */
public abstract class AnalysisEventListenerAdapter<T> extends AnalysisEventListener<T> {
    @Override
    public void doAfterAllAnalysed(AnalysisContext analysisContext) {}
}
