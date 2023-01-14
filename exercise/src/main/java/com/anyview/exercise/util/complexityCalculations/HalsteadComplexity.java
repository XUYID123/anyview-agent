package com.anyview.exercise.util.complexityCalculations;



import com.anyview.exercise.util.complexityCalculations.antlr4.CPP14Parser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;

import java.util.ArrayList;

/**
 * 程序长度复杂度
 *
 */
public class HalsteadComplexity {

    private ParserRuleContext t;

    public HalsteadComplexity(ParserRuleContext t) {
        this.t = t;
    }

    public int calculateHalsteadComplexity(){
        int hc = 0;
        ArrayList<ParseTree> functions = (ArrayList<ParseTree>) Trees.findAllRuleNodes(t, CPP14Parser.RULE_functionDefinition);

        ArrayList<ParseTree> declaration = (ArrayList<ParseTree>) Trees.findAllRuleNodes(t, CPP14Parser.RULE_initDeclaratorList);

        for (ParseTree p:
                declaration) {
            hc += calculateHc(p);
        }

        for (ParseTree p:
                functions) {
            ArrayList<ParseTree> expression = (ArrayList<ParseTree>)Trees.findAllRuleNodes(p, CPP14Parser.RULE_expression);
            for(ParseTree se : expression){
                hc += calculateHc(se);
            }

        }
        return hc;
    }

    private  int calculateHc(ParseTree t) {
        int uoptNum = getUnaryOperatorsNum(t);
        int boptNum = getBinaryOperatorsNum(t);
        int toptNum = getTernaryOperatorsNum(t);
        int brackNum = getBracketsNum(t);
        int OperatorSum = uoptNum + boptNum + toptNum ;//+ brackNum;
        int OperationNum = 0;
        if(boptNum == 0){
            OperationNum = uoptNum + toptNum * 3 + brackNum;
        }else{
            OperationNum = uoptNum + (boptNum + 1) + toptNum * 3 + brackNum;
        }
        return OperatorSum + OperationNum;
    }

    private  int getBracketsNum(ParseTree t) {
        int rparen = Trees.findAllTokenNodes(t, CPP14Parser.RightParen).size();// )
        int rbrack = Trees.findAllTokenNodes(t, CPP14Parser.RightBracket).size();// ]

        return rparen + rbrack;
    }

    private  int getTernaryOperatorsNum(ParseTree t) {
        return Trees.findAllTokenNodes(t, CPP14Parser.Question).size();
    }

    private  int getBinaryOperatorsNum(ParseTree t) {

        int add = Trees.findAllTokenNodes(t, CPP14Parser.Plus).size();//+
        int sub = Trees.findAllTokenNodes(t, CPP14Parser.Minus).size();//-
        int mul = Trees.findAllTokenNodes(t, CPP14Parser.Star).size();//*
        int div = Trees.findAllTokenNodes(t, CPP14Parser.Div).size();//'/'
        int assign = Trees.findAllTokenNodes(t, CPP14Parser.Assign).size();//=
        int gt = Trees.findAllTokenNodes(t, CPP14Parser.Greater).size();//>
        int lt = Trees.findAllTokenNodes(t, CPP14Parser.Less).size();//<
        int bitand = Trees.findAllTokenNodes(t, CPP14Parser.And).size();//&
        int bitor = Trees.findAllTokenNodes(t, CPP14Parser.Or).size();//|
        int caret = Trees.findAllTokenNodes(t, CPP14Parser.Caret).size();//^
        int mod = Trees.findAllTokenNodes(t, CPP14Parser.Mod).size();//%
        int add_assign = Trees.findAllTokenNodes(t, CPP14Parser.PlusAssign).size();//+=
        int sub_assign = Trees.findAllTokenNodes(t, CPP14Parser.MinusAssign).size();//-=
        int mul_assign = Trees.findAllTokenNodes(t, CPP14Parser.StarAssign).size();//*=
        int div_assign = Trees.findAllTokenNodes(t, CPP14Parser.DivAssign).size();// /=
        int and_assign = Trees.findAllTokenNodes(t, CPP14Parser.AndAssign).size();//&=
        int or_assign = Trees.findAllTokenNodes(t, CPP14Parser.OrAssign).size();//|=
        int xor_assign = Trees.findAllTokenNodes(t, CPP14Parser.XorAssign).size();//^=
        int mod_assign = Trees.findAllTokenNodes(t, CPP14Parser.ModAssign).size();//%=
        int equal = Trees.findAllTokenNodes(t, CPP14Parser.Equal).size();// ==
        int le = Trees.findAllTokenNodes(t, CPP14Parser.LessEqual).size();//<=
        int ge = Trees.findAllTokenNodes(t, CPP14Parser.GreaterEqual).size();//>=
        int lshift_assign = Trees.findAllTokenNodes(t, CPP14Parser.LeftShiftAssign).size();// <<=
        int rshift_assign = Trees.findAllTokenNodes(t, CPP14Parser.RightShiftAssign).size();// >>=
        int notequal = Trees.findAllTokenNodes(t, CPP14Parser.NotEqual).size();//!=
        int and = Trees.findAllTokenNodes(t, CPP14Parser.AndAnd).size();//&&
        int or = Trees.findAllTokenNodes(t, CPP14Parser.OrOr).size();//||
        int dot = Trees.findAllTokenNodes(t, CPP14Parser.Dot).size();//.

        int sum = add + sub + mul + div + assign + gt + lt + bitand + bitor + caret + mod +
                mod_assign + add_assign + sub_assign + mul_assign + div_assign + and_assign + or_assign +
                xor_assign + equal + le + ge + lshift_assign + rshift_assign  + notequal + and + or + dot;

        return sum;
    }

    public  int getUnaryOperatorsNum(ParseTree t) {
        int bang = Trees.findAllTokenNodes(t, CPP14Parser.Not).size();//!
        int tilde = Trees.findAllTokenNodes(t, CPP14Parser.Tilde).size();//~
        int inc = Trees.findAllTokenNodes(t, CPP14Parser.PlusPlus).size();//++
        int dec = Trees.findAllTokenNodes(t, CPP14Parser.MinusMinus).size();//--

        int sum = bang + tilde + inc + dec;
        return sum;
    }
}
