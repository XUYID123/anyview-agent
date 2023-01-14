package com.anyview.exercise.util.complexityCalculations;



import com.anyview.exercise.util.complexityCalculations.antlr4.CPP14Parser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DataStructureUtil {
    private final Map<String, Integer> weightMap;

    private final int BYTE_WEIGHT = 1;

    private final int CHAR_WEIGHT = 2;

    private final int SHORT_WEIGHT = 2;

    private final int INT_WEIGHT = 4;

    private final int LONG_WEIGHT = 8;

    private final int FLOAT_WEIGHT = 8;

    private final int DOUBLE_WEIGHT = 16;

    private final int UNKNOWN_STRUCT = 2;

    private int weight;


    public DataStructureUtil() {
        weightMap = new HashMap<>();
        weightMap.put("byte", BYTE_WEIGHT);
        weightMap.put("int", INT_WEIGHT);
        weightMap.put("long", LONG_WEIGHT);
        weightMap.put("float", FLOAT_WEIGHT);
        weightMap.put("double", DOUBLE_WEIGHT);
        weightMap.put("short", SHORT_WEIGHT);
        weightMap.put("char", CHAR_WEIGHT);
    }


    public int getDataStructureComplexity(ParserRuleContext t) {
        ArrayList<ParseTree> structDeclaration = (ArrayList<ParseTree>) Trees.findAllRuleNodes(t, CPP14Parser.RULE_simpleDeclaration);
//        ArrayList<ParseTree> functions = (ArrayList<ParseTree>) Trees.findAllRuleNodes(t, CPP14Parser.RULE_functionDefinition);
//        System.out.println("定义：");
//        structDeclaration.forEach(sd-> System.out.println(sd.getText()));
        structDeclaration.forEach(sd -> {
            if (Trees.findAllTokenNodes(sd, CPP14Parser.Typedef).size()!=0) {
                calculateStruct(sd);
                calculateTypedef(sd);
            } else if (Trees.findAllRuleNodes(sd, CPP14Parser.RULE_classSpecifier).size() != 0) {
                calculateStruct(sd);
            }
            else if (!Trees.findAllRuleNodes(sd, CPP14Parser.RULE_typeSpecifier).isEmpty()) {
                calculateDeclarationVariables(sd);
            }
        });
//        System.out.println("权重比：");
//        weightMap.forEach((s,i)-> System.out.println(s+":"+i));
        return weight;
    }


    private void calculateTypedef(ParseTree sd) {
        if (Trees.findAllRuleNodes(sd, CPP14Parser.RULE_initDeclaratorList).size() != 0) {
            String beforeRename = ((ArrayList<ParseTree>) Trees.findAllRuleNodes(sd, CPP14Parser.RULE_typeSpecifier)).get(0).getText();
            ParseTree afterRename = ((ArrayList<ParseTree>) Trees.findAllRuleNodes(sd, CPP14Parser.RULE_initDeclaratorList)).get(0);
            Integer weight = weightMap.get(beforeRename);
            if (weight != null) {
                ArrayList<ParseTree> directDeclarator = (ArrayList<ParseTree>) Trees.findAllRuleNodes(afterRename, CPP14Parser.RULE_declaratorid);
                directDeclarator.forEach(d -> {weightMap.put(d.getText(), weight);
//                    System.out.println("设置权重："+d.getText()+"     "+weight);
                });
            }
        } else {
            String beforeRename = ((ArrayList<ParseTree>) Trees.findAllRuleNodes(sd, CPP14Parser.RULE_typeSpecifier)).get(0).getText();
            String afterRename = ((ArrayList<ParseTree>) Trees.findAllRuleNodes(sd, CPP14Parser.RULE_typeSpecifier)).get(0).getText();
            Integer weight = weightMap.get(beforeRename);
            if (weight != null) {
                weightMap.put(afterRename, weight);
            }
        }
    }

    private void calculateStruct(ParseTree sd) {
        if (Trees.findAllRuleNodes(sd, CPP14Parser.RULE_classSpecifier).size() != 0) {
            ParseTree struct = ((ArrayList<ParseTree>) Trees.findAllRuleNodes(sd, CPP14Parser.RULE_typeSpecifier)).get(0);
            String structName = getStructName(sd.getText());
            if (structName != null) {
                weightMap.put(structName, getWeightByStructDeclarationList(struct));
//                System.out.println("设置权重："+structName+"     "+getWeightByStructDeclarationList(struct));
            } else {
                weightMap.put(struct.getText(), getWeightByStructDeclarationList(struct));
//                System.out.println("设置权重："+struct.getText()+"     "+getWeightByStructDeclarationList(struct));
            }
        }
    }

    private void calculateDeclarationVariables(ParseTree sd) {
        String typeName = ((ArrayList<ParseTree>) Trees.findAllRuleNodes(sd, CPP14Parser.RULE_typeSpecifier)).get(0).getText();
        ArrayList<ParseTree> directDeclarator = (ArrayList<ParseTree>) Trees.findAllRuleNodes(sd, CPP14Parser.RULE_declarator);
        for (ParseTree d : directDeclarator) {
            int dim = getDim(d.getText());
            weight += getWeight(typeName) * dim;
//            System.out.println("计算类型："+d.getText()+"     "+getWeight(typeName) * dim);
//            System.out.println("目前权重："+weight);
        }
    }

    private int getDim(String input) {
        int dim = 1;
        String regex = "\\[(\\d+)\\]";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);
        while (matcher.find()) {
            dim *= Integer.parseInt(matcher.group(1));
        }
        return dim;
    }

    private int getWeightByStructDeclarationList(ParseTree t) {
        ArrayList<ParseTree> typeNames = (ArrayList<ParseTree>) Trees.findAllRuleNodes(t, CPP14Parser.RULE_simpleTypeSpecifier);
        return typeNames.stream().mapToInt(ty -> getWeight(ty.getText())).sum();
    }

    private String getStructName(String input) {
        String regex = "struct(\\w+)\\{";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);
        if (matcher.find()) {
            return "struct" + matcher.group(1);
        }
        return null;
    }

    private Integer getWeight(String type) {
        Integer weight = weightMap.get(type);
        return weight == null ? UNKNOWN_STRUCT : weight;
    }
}
