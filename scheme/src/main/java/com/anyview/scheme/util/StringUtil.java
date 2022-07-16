package com.anyview.scheme.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 字符串相关工具
 * @author fzw
 * @date 2022-06-24 21:52
 */
public class StringUtil {

    /** 分割字符串，但是保留分割符 如: 132 以字符串“3”分割，将的到：list(1,3,2)*/
    public static List<String> keepLabelSplit(String str, String splitStr) {
        List<String> result = new ArrayList<String>();
        Pattern p = Pattern.compile(splitStr);
        Matcher m = p.matcher(str);
        while(m.find()){
            result.add(m.group());
        }
        String regEx = String.join("|", result);
        return Arrays.asList(str.split("((?<="+regEx+")|(?="+regEx+"))"));
    }
}
