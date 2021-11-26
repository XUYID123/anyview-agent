package com.anyview.scheme.service.excel.knowledgepoint.analysis;

/**
 * 分析工具的父类
 * @author fzw
 * @date 2021-11-25 11:29
 */
public interface AnalysisUtil<T> {

    /**
     * 对sheet中获取到的某一个对象进行分析
     * @param object 某一行接收到的对象
     */
    void analysis(T object);


    /**
     * 获取所有分析章节时出现的问题信息
     * @return 出错信息
     */
    String getMessage();

    /**
     * 判断获取过的所有章节是否是合理的
     */
    boolean isLegitimate ();
}
