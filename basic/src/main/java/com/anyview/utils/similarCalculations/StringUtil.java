package com.anyview.utils.similarCalculations;

import java.util.List;

/**
 * 字符处理工具
 * @Author hwy
 * @Date 2021/4/8
 */

public class StringUtil {

    /**
     * 将源字符串的"<",">"和"&"改为html的元素
     * @param str
     * @return
     */
    public static String stringToHtml(String str) {
        StringBuffer hb = new StringBuffer();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            switch (c) {
                case '<':
                    hb.append("&lt;");
                    break;
                case '>':
                    hb.append("&gt;");
                    break;
                case '&':
                    hb.append("&amp;");
                    break;
                default:
                    hb.append(c);
            }
        }
        return hb.toString();
    }

    /**
     * 仿js的Array.join()方法
     * @param <T>
     * @param list
     * @param separator
     * @return
     */
    public static <T> String join(List<T> list, String separator) {
        if(list == null) return "";
        return join(list.toArray(),separator);
    }

    /**
     * 仿js的Array.join()方法
     * @param <T>
     * @param array
     * @param separator
     * @return
     */
    public static <T> String join(T[] array, String separator) {
        StringBuilder result = new StringBuilder(array[0].toString());
        for(int i = 1 ; i < array.length ; i++) {
            result.append(separator + array[i].toString());
        }
        return result.toString();
    }

}
