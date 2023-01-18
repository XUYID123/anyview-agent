package com.anyview.exercise.util.complexityCalculations;




import com.anyview.exercise.util.complexityCalculations.antlr4.CPP14Parser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;

import java.util.ArrayList;

/**
 * 圈复杂度
 */
public class CyclomaticComplexity {

    private ParserRuleContext t;

    public CyclomaticComplexity(ParserRuleContext t) {
        this.t = t;
    }

    public int calculateCyclomaticComplexity() {
        ArrayList<ParseTree> functions = (ArrayList<ParseTree>) Trees.findAllRuleNodes(t, CPP14Parser.RULE_functionDefinition);
        int c = 0, p = 0;
        for (ParseTree function :
                functions) {
            ArrayList<ParseTree> ifStatement = (ArrayList<ParseTree>) Trees.findAllTokenNodes(function, CPP14Parser.If);
            ArrayList<ParseTree> caseStatement = (ArrayList<ParseTree>) Trees.findAllTokenNodes(function, CPP14Parser.Case);
            ArrayList<ParseTree> defaultStatement = (ArrayList<ParseTree>) Trees.findAllTokenNodes(function, CPP14Parser.Default);
            ArrayList<ParseTree> whileStatement = (ArrayList<ParseTree>) Trees.findAllTokenNodes(function, CPP14Parser.While);
            ArrayList<ParseTree> forStatement = (ArrayList<ParseTree>) Trees.findAllTokenNodes(function, CPP14Parser.For);
            ArrayList<ParseTree> questionStatement = (ArrayList<ParseTree>) Trees.findAllTokenNodes(function, CPP14Parser.Question);
            p = ifStatement.size() + caseStatement.size() + defaultStatement.size()
                    + whileStatement.size() + forStatement.size() + questionStatement.size() + 1;
            c += p;
        }
        return c;
    }
}
