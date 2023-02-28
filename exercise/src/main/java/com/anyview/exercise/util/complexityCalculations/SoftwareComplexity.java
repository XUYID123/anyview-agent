package com.anyview.exercise.util.complexityCalculations;

import com.anyview.exercise.util.complexityCalculations.antlr4.CPP14Lexer;
import com.anyview.exercise.util.complexityCalculations.antlr4.CPP14Parser;
import lombok.AllArgsConstructor;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.ParserRuleContext;

@AllArgsConstructor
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
        halsteadComplexity = new HalsteadComplexity(t).calculateHalsteadComplexity();
        nestedComplexity = new NestedComplexity(t).calculateNestedComplexity();
        dataStructureComplexity = new DataStructureComplexity(t).calculateDataStructureComplexity();
        faninFanoutComplexity = new FanInFanOutComplexity(t).calculateFanInFanOutComplexity();
    }

    public static SoftwareComplexity defaultComplexity(){
        return new SoftwareComplexity(2,30,3,20,3);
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
