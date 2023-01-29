package com.anyview.exercise.util.complexityCalculations;



import org.antlr.v4.runtime.ParserRuleContext;

/**
 *
 * 数据结构复杂度
 */
public class DataStructureComplexity {

    private ParserRuleContext t;


    public DataStructureComplexity(ParserRuleContext t) {
        this.t = t;
    }


    public int calculateDataStructureComplexity() {
        DataStructureUtil dataStructureUtil = new DataStructureUtil();
        return dataStructureUtil.getDataStructureComplexity(t);
    }


}
