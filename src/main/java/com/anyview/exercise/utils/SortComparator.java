package com.anyview.exercise.utils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;

/**
 * @Author xql
 * @description 做题数据排序的Comparator
 */
public class SortComparator implements Comparator<Object> {

    private String sortPropertyName;
    // 中文比较
    Collator collator = Collator.getInstance(Locale.SIMPLIFIED_CHINESE);

    private String defaultPropertyName;

    @Override
    public int compare(Object o1, Object o2) {
        Method method;
        // 首字母大写
        if (sortPropertyName == null || sortPropertyName.equals("")) {
            sortPropertyName = defaultPropertyName;
        }
        sortPropertyName = sortPropertyName.substring(0, 1).toUpperCase() + sortPropertyName.substring(1);
        try {
            // 拿到对应方法
            method = o1.getClass().getMethod("get" + sortPropertyName);
            Object v1 = method.invoke(o1);
            Object v2 = method.invoke(o2);
            // 判空
            if (null == v1 && null == v2) return 0;
            if (null == v1) return -1;
            if (null == v2) return 1;
            // 数字比较
            if (v1 instanceof Long) return Long.compare((long) v1, (long) v2);
            if (v1 instanceof Integer) return Integer.compare((int) v1, (int) v2);
            if (v1 instanceof Float) return Float.compare((float) v1, (float) v2);
            String s1 = v1.toString();
            String s2 = v2.toString();
            // xx/xx形式
            if (s1.contains("/")) {
                int index1 = s1.indexOf("/");
                String sf1 = s1.substring(0, index1);
                String se1 = s1.substring(index1 +1);
                int index2 = s2.indexOf("/");
                String sf2 = s2.substring(0, index2);
                String se2 = s2.substring(index2 +1);
                try {
                    int a1 = Integer.parseInt(sf1);
                    int b1 = Integer.parseInt(se1);
                    int a2 = Integer.parseInt(sf2);
                    int b2 = Integer.parseInt(se2);
                    if (a1 == a2) return b1 - b2;
                    return a1 - a2;
                } catch (Exception e) {
                    return collator.compare(s1, s2);
                }
            }
            // 其他形式均字符比较
            return collator.compare(s1, s2);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public SortComparator(String sortPropertyName, String defaultPropertyName) {
        this.sortPropertyName = sortPropertyName;
        this.defaultPropertyName = defaultPropertyName;
    }
}
