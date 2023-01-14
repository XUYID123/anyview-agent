package com.anyview.exercise.util.complexityCalculations;

import com.anyview.exercise.util.complexityCalculations.antlr4.CPP14Parser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;

import java.util.ArrayList;

/**
 * 嵌套复杂度
 */
public class NestedComplexity {

    private ParserRuleContext t;

    public NestedComplexity(ParserRuleContext t) {
        this.t = t;
    }

    public int calculateNestedComplexity(){
        int nc = 0;
        ArrayList<ParseTree> functions = (ArrayList<ParseTree>) Trees.findAllRuleNodes(t, CPP14Parser.RULE_functionDefinition);
        for (ParseTree p:
                functions) {

            int temp = 0;
            int tmax = 0;
            int comp = 0;
            boolean str = false;

            String s = p.getText();

            for(int k = 0; k<s.length(); k++){
                char c = s.charAt(k);
                if(c == '{' && !str){
                    comp ++;
                }
                if(c == '"'){
                    str = !str;
                }
                if(c == '}' && !str){
                    temp = comp;
                    if(temp > tmax){
                        tmax = temp;
                    }
                    comp--;
                }
            }
            tmax -= 1;
            if(nc < tmax){
                nc = tmax;
            }
        }
        return nc;
    }

}
