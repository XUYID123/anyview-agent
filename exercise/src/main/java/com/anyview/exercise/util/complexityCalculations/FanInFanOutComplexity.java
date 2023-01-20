package com.anyview.exercise.util.complexityCalculations;


import com.anyview.exercise.util.complexityCalculations.antlr4.CPP14Parser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 扇入扇出复杂度
 */
public class FanInFanOutComplexity {

    private ParserRuleContext t;

    public FanInFanOutComplexity(ParserRuleContext t) {
        this.t = t;
    }

    public int calculateFanInFanOutComplexity(){
        int temphc = 0;
        ArrayList<ParseTree> functions = (ArrayList<ParseTree>) Trees.findAllRuleNodes(t, CPP14Parser.RULE_functionDefinition);
        List<String> functionCall = new LinkedList<>();

        for (ParseTree function :
                functions) {
            ArrayList<ParseTree> simpleDeclaration = (ArrayList<ParseTree>) Trees.findAllRuleNodes(function, CPP14Parser.RULE_simpleDeclaration);
            simpleDeclaration.forEach(sd -> functionCall.addAll(getFunctionName(sd.getText())));
        }

        for (ParseTree function :
                functions) {
            String s = function.getChild(1).getText();
            String functionName = s.substring(0, s.indexOf('('));
            for (String fc :
                    functionCall) {
                if (fc.equals(functionName)) {
                    List<ParseTree> variableDefinitions = getVariableDefinitions(function);
                    List<ParseTree> variables = getVariables(function);
                    Set<String> variableDefinitionSet = new HashSet<>();
                    Set<String> variableSet = new HashSet<>();
                    variableDefinitions.forEach(vd -> variableDefinitionSet.add(vd.getText()));
                    variables.forEach(v -> variableSet.add(v.getText()));
                    variableSet.removeAll(variableDefinitionSet);
                    temphc += variableSet.size();
                }
            }
        }
        return temphc;

    }

    private  List<String> getFunctionName(String input) {
        List<String> list = new LinkedList<>();
        String pattern = "([a-zA-Z_][a-zA-Z_0-9]*)\\(";

        Pattern r = Pattern.compile(pattern);
        Matcher m = r.matcher(input);
        while (m.find()) {
            list.add(m.group(1));
        }
        return list;
    }

    private  List<ParseTree> getVariableDefinitions(ParseTree function) {
        ArrayList<ParseTree> variableDefinitions = new ArrayList<>();
        ArrayList<ParseTree> simpleDeclaration = (ArrayList<ParseTree>) Trees.findAllRuleNodes(function, CPP14Parser.RULE_simpleDeclaration);
        simpleDeclaration.stream().filter(vd -> !Trees.findAllRuleNodes(vd, CPP14Parser.RULE_simpleTypeSpecifier).isEmpty()).forEach(vd -> {
            ArrayList<ParseTree> temp = (ArrayList<ParseTree>) Trees.findAllRuleNodes(vd, CPP14Parser.RULE_declarator);
            variableDefinitions.addAll(temp);
        });
        ArrayList<ParseTree> parameterDeclaration = (ArrayList<ParseTree>) (Trees.findAllRuleNodes(function, CPP14Parser.RULE_parameterDeclaration));
        parameterDeclaration.forEach(pd->{
            ArrayList<ParseTree> declaratorid = (ArrayList<ParseTree>) Trees.findAllRuleNodes(pd, CPP14Parser.RULE_declaratorid);
            if (declaratorid!=null && !declaratorid.isEmpty()) {
                variableDefinitions.add(declaratorid.get(0));
            }
        });
        return variableDefinitions;
    }

    private  List<ParseTree> getVariables(ParseTree function) {
        ArrayList<ParseTree> functionBody = (ArrayList<ParseTree>) Trees.findAllRuleNodes(function, CPP14Parser.RULE_functionBody);
        ArrayList<ParseTree> var = (ArrayList<ParseTree>) Trees.findAllRuleNodes(functionBody.get(0), CPP14Parser.RULE_idExpression);
        ArrayList<ParseTree> simpleDeclaration = (ArrayList<ParseTree>) Trees.findAllRuleNodes(function, CPP14Parser.RULE_simpleDeclaration);
        List<String> functionCall = new LinkedList<>();
        simpleDeclaration.forEach(sd -> functionCall.addAll(getFunctionName(sd.getText())));
        return var.stream()
                .filter(sd -> !functionCall.contains(sd.getText()))
                .filter(v->v.getParent() instanceof CPP14Parser.PrimaryExpressionContext )
                .collect(Collectors.toList());
    }

}
