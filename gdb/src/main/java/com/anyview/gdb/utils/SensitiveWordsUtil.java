package com.anyview.gdb.utils;

import com.anyview.gdb.enums.MatchType;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.*;

/**
 * @author kyr
 * @date 2022-11-20
 * @description 基于DFA算法对用户代码进行敏感词检索
 */
//https://blog.csdn.net/imVainiycos/article/details/123234477
@Component
@ConfigurationProperties(prefix = "sensitivewords")
public class SensitiveWordsUtil {
    /**
     * 敏感词，函数名，禁止用户调用某些函数
     */
    private String[] funcname;

    private static Map<Object, Object> sensitiveWordsMap;

    private static final String END_FLAG = "end";

    public void setFuncname(String[] funcName){
        this.funcname = funcName;
    }

    @PostConstruct
    public void init(){
        if (funcname == null || funcname.length == 0) {
            throw new IllegalArgumentException("敏感词列表为空");
        }
        sensitiveWordsMap = new HashMap<>(funcname.length);

        Map<Object, Object> currentMap;
        Map<Object, Object> subMap;

        for (String currentWord: funcname) {
            if (currentWord == null) {
                continue;
            }
            currentMap = sensitiveWordsMap;
            for (int i = 0; i < currentWord.length(); i++) {
                char c = currentWord.charAt(i);
                subMap = (Map<Object, Object>) currentMap.get(c);
                if (subMap == null) {
                    subMap = new HashMap<>();
                    currentMap.put(c, subMap);
                    currentMap = subMap;
                } else {
                    currentMap = subMap;
                }
                if (i == currentWord.length() - 1) {
                    //如果是最后一个字符，则put一个结束标志，这里只需要保存key就行了，value为null可以节省空间。
                    //如果不是最后一个字符，则不需要存这个结束标志，同样也是为了节省空间。
                    currentMap.put(END_FLAG, null);
                }
            }
        }
    }


    public static Set<String> getSensitiveWords(String text, MatchType matchType) {
        if (text == null || text.trim().length() == 0) {
            throw new IllegalArgumentException("用户代码为空");
        }
        Set<String> sensitiveWords = new HashSet<>();
        for (int i = 0; i < text.length(); i++) {
            int sensitiveWordLength = getSensitiveWordLength(text, i);
            if (sensitiveWordLength > 0) {
                String sensitiveWord = text.substring(i, i + sensitiveWordLength);
                sensitiveWords.add(sensitiveWord);
                if (matchType == MatchType.MIN_MATCH) {
                    break;
                }
                i = i + sensitiveWordLength - 1;
            }
        }
        return sensitiveWords;
    }

    public static int getSensitiveWordLength(String text, int startIndex) {
        if (text == null || text.trim().length() == 0) {
            throw new IllegalArgumentException("The input text must not be empty.");
        }
        char currentChar;
        Map<Object, Object> currentMap = sensitiveWordsMap;
        int wordLength = 0;
        boolean endFlag = false;
        for (int i = startIndex; i < text.length(); i++) {
            currentChar = text.charAt(i);
            Map<Object, Object> subMap = (Map<Object, Object>) currentMap.get(currentChar);
            if (subMap == null) {
                break;
            } else {
                wordLength++;
                if (subMap.containsKey(END_FLAG)) {
                    endFlag = true;
                } else {
                    currentMap = subMap;
                }
            }
        }
        if (!endFlag) {
            wordLength = 0;
        }
        return wordLength;
    }
}
