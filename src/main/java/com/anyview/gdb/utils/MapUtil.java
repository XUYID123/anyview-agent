package com.anyview.gdb.utils;

import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * @author lrd
 * @Maintainer lrd
 */
@Slf4j
public class MapUtil {
    /**
     * 将对象部分字段转入map
     * 注意该对象必须实现对应字段的getXxx方法或isXxx 最好用@Data注释
     * @param obj 对象
     * @param list 字段名称
     * @return
     */
    public static Map<String, Object> setFieldValueToMap(Object obj, String... list) {
        Map<String, Object> map = new HashMap<>(list.length);
        for (String fieldName : list) {
            String methodName = null;
            Method method = null;
            //先找get方法再找is前缀方法
            try {
                methodName = "get"+Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                method = obj.getClass().getMethod(methodName);
            } catch (NoSuchMethodException e) {
                methodName = "is"+Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                try {
                    method = obj.getClass().getMethod(methodName);
                } catch (NoSuchMethodException noSuchMethodException) {
                    log.error("在{}类中找不到名为{}的方法",obj.getClass().getName(),methodName);
                    log.error(e.getMessage());
                    throw new RuntimeException("编译器内部获取字段异常");
                }
            }
            try {
                map.put(fieldName, method.invoke(obj));
            } catch (IllegalAccessException | InvocationTargetException e) {
                e.printStackTrace();
            }
        }
        return map;
    }
}
