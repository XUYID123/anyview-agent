package com.anyview.scheme.util;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author hjq
 * @date 2022/9/21 18:19
 * <p>
 * 代码补全的工具类
 */
@Component
public class CompleteUtil {
    /**
     * C语言关键字
     */
    private final String[] keyWords = {"auto", "short", "int", "long", "float", "double", "char", "struct", "union", "enum",
            "typedef", "const", "unsigned", "signed", "extern", "register", "static", "volatile", "void", "if", "else", "switch",
            "for", "do", "while", "goto", "continue", "break","default","sizeof", "return"};

    /**
     *  匹配规则:第一个只能是字母或下划线，后面是字母数字或者下划线
     */
    Pattern pattern = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");
    /**
     * 将题目中的英文提取出来，存在map集合里
     * @param content 题目内容
     * @return 处理好的map
     */
    public Map<String, Integer> findWord(String content) {
        Map<String, Integer> map = new HashMap<>(16);

        //将题目的英文提取出来，存在map里，键是关键字，值是该关键字的权重分数，从10001开始
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            //如果是C语言的关键字，则跳过
            if (isKeyWord(matcher.group(0))) {
                continue;
            }
            //第一次匹配该关键字
            else if (!map.containsKey(matcher.group(0))) {
                map.put(matcher.group(0), 10001);
            }
            //第一次之后，权重分数在原有基础上加一
            else {
                map.put(matcher.group(0), map.get(matcher.group(0)) + 1);
            }
        }
        return map;

    }

    /**
     * 判断是不是C语言关键字
     * @param word 关键字
     * @return 成功或失败
     */
    public boolean isKeyWord(String word) {
        for (String keyWord : keyWords) {
            if (keyWord.equals(word)) {
                return true;
            }
        }
        return false;
    }
}
