package com.anyview.scheme.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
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
    private final String[] keyWords = {"int", "short", "auto", "long", "float", "double", "char", "struct", "union", "enum",
            "typedef", "const", "unsigned", "signed", "extern", "register", "static", "volatile", "void", "if", "else", "switch",
            "for", "do", "while", "goto", "continue", "break", "default", "sizeof", "return"};

    /**
     * 匹配规则:第一个只能是字母或下划线，后面是字母数字或者下划线
     */
    Pattern pattern = Pattern.compile("[a-zA-Z_][a-zA-Z0-9_]*");


    /**
     * 判断不是C语言关键字：传过来的数据是C语言关键字则返回false，不是C语言关键字返回true
     *
     * @param word 关键字
     * @return 成功或失败
     */
    public boolean notKeyWord(String word) {
        for (String keyWord : keyWords) {
            if (keyWord.equals(word)) {
                return false;
            }
        }
        return true;
    }


    /**
     * 将编程题题目中的英文提取出来，存在map集合里
     *
     * @param content 题目内容
     * @return 处理好的map
     */
    public Map<String, Integer> findWord(String content) {
        if (content != null && !"".equals(content)) {
            Map<String, Integer> map = new HashMap<>(16);
            //将题目的英文提取出来，存在map里，键是关键字，值是该关键字的权重分数，从10001开始
            Matcher matcher = pattern.matcher(content);
            while (matcher.find()) {
                //如果不是C语言的关键字且长度小于等于64，才继续
                if (notKeyWord(matcher.group(0))&&matcher.group(0).length()<=64) {
                    //第一次匹配该关键字
                    if (!map.containsKey(matcher.group(0))) {
                        map.put(matcher.group(0), 10001);
                    }
                    //第一次之后，权重分数在原有基础上加一
                    else {
                        map.put(matcher.group(0), map.get(matcher.group(0)) + 1);
                    }
                }
            }
            return map;
        }
        return null;
    }

    /**
     * 将实验题中的英文(不包含C语言关键字，XXX.cpp,课后复习中的Anyview)提取出来存到map
     *
     * @param beforeClass 课前预习
     * @param onClass     课堂学习
     * @param afterClass  课后复习
     * @param subject     课堂目的
     * @return 处理好的map
     */
    public Map<String, Integer> labFindWord(String beforeClass, String onClass, String afterClass, String subject) {
        HashMap<String, Integer> map = new HashMap<>(16);
        handleLabWork(beforeClass, map);
        handleLabWork(onClass, map);
        handleLabWork(afterClass, map);
        handleLabWork(subject, map);
        return map;
    }

    /**
     * 处理课堂预习课后复习等内容,这些内容是HTML格式,使用jsoup处理
     *思路是：获取全部的文本内容，在提取代码补全
     * @param content 课堂预习等字符串
     * @param map     用于存储的map
     */
    private void handleLabWork(String content, Map<String, Integer> map) {
        if (content != null && !"".equals(content)) {
            Document document = Jsoup.parse(content);
            Element element = document.getAllElements().first();
            if (element!=null) {
                //获取全部文本内容
                content= element.text();
                //去除课后复习课堂学习等地方的xxx.cpp,还有Anyview还有DC02PE23,YX01,KT01等
                content=content.replaceAll("[a-zA-Z0-9_]*?.cpp|Anyview|[A-Z]{2}\\d{2}", "");
                Matcher matcher = pattern.matcher(content);
                while (matcher.find()) {
                    String word =matcher.group(0);
                    //如果不是C语言的关键字且长度小于等于64，才继续
                    if (notKeyWord(word)&&word.length()<=64) {
                        //第一次匹配该关键字
                        if (!map.containsKey(word)) {
                            map.put(word, 10001);
                        }
                        //第一次之后，权重分数在原有基础上加一
                        else {
                            map.put(word, map.get(word) + 1);
                        }
                    }
                }
            }
        }
    }
}
