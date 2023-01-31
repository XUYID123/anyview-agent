package com.anyview.exercise.util.complexityCalculations;

import com.anyview.exercise.util.complexityCalculations.antlr4.CPP14Lexer;
import com.anyview.exercise.util.complexityCalculations.antlr4.CPP14Parser;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.ParserRuleContext;

public class SoftwareComplexity {

    /**
     * 圈复杂度
     */
    private double cyclomaticComplexity;

    /**
     * 数据结构复杂度
     */
    private double dataStructureComplexity;

    /**
     * 扇入扇出复杂度
     */
    private double faninFanoutComplexity;

    /**
     * 程序长度复杂度
     */
    private double halsteadComplexity;

    /**
     * 嵌套复杂度
     */
    private double nestedComplexity;

    public SoftwareComplexity(String code){
        Lexer lexer = new CPP14Lexer(CharStreams.fromString(code));
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        CPP14Parser parser = new CPP14Parser(tokens);
        ParserRuleContext t = parser.translationUnit();
        cyclomaticComplexity = new CyclomaticComplexity(t).calculateCyclomaticComplexity();
        try {
            dataStructureComplexity = new DataStructureComplexity(t).calculateDataStructureComplexity();
        } catch (Exception exception) {
            exception.printStackTrace();
            //数据结构复杂度添加兜底
            dataStructureComplexity = 4000;
        }
        try {
            faninFanoutComplexity = new FanInFanOutComplexity(t).calculateFanInFanOutComplexity();
        } catch (Exception exception) {
            exception.printStackTrace();
            //扇入扇出复杂度添加兜底
            faninFanoutComplexity = 2;
        }
        halsteadComplexity = new HalsteadComplexity(t).calculateHalsteadComplexity();
        nestedComplexity = new NestedComplexity(t).calculateNestedComplexity();
    }

    public double getCyclomaticComplexity() {
        return cyclomaticComplexity;
    }

    public double getDataStructureComplexity() {
        return dataStructureComplexity;
    }

    public double getFaninFanoutComplexity() {
        return faninFanoutComplexity;
    }

    public double getHalsteadComplexity() {
        return halsteadComplexity;
    }

    public double getNestedComplexity() {
        return nestedComplexity;
    }
}
