package com.anyview.gdb.aop;

import com.anyview.gdb.aop.annotation.DecodeBase64;
import com.anyview.gdb.utils.DecodeUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Base64解码切面
 * 用于处理被@DecodeBase64注解标记的方法
 * 
 * @author zg
 */
@Aspect
@Component
@Slf4j
public class DecodeBase64Aspect {

    // Base64编码的正则表达式模式
    private static final Pattern BASE64_PATTERN = 
            Pattern.compile("^([A-Za-z0-9+/]{4})*([A-Za-z0-9+/]{4}|[A-Za-z0-9+/]{3}=|[A-Za-z0-9+/]{2}==)$");

    @Pointcut("@annotation(com.anyview.gdb.aop.annotation.DecodeBase64)")
    public void decodeBase64() {}

    @Around("decodeBase64()")
    public Object doAround(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        // 获取注解信息
        MethodSignature signature = (MethodSignature) proceedingJoinPoint.getSignature();
        Method method = signature.getMethod();
        DecodeBase64 annotation = method.getAnnotation(DecodeBase64.class);
        
        // 获取包含和排除的字段列表
        Set<String> includeFields = new HashSet<>(Arrays.asList(annotation.includeFields()));
        Set<String> excludeFields = new HashSet<>(Arrays.asList(annotation.excludeFields()));
        // 获取方法参数
        Object[] args = proceedingJoinPoint.getArgs();
        if (args != null && args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                if (args[i] != null) {

                    args[i] = processObject(args[i], includeFields, excludeFields, "");
                }
            }
        }
        return proceedingJoinPoint.proceed(args);
    }

    /**
     * 处理对象，递归检查所有字段
     * 
     * @param obj 需要处理的对象
     * @param includeFields 包含的字段集合
     * @param excludeFields 排除的字段集合
     * @param fieldPath 当前字段路径，用于嵌套对象的字段过滤
     * @return 处理后的对象
     */
    private Object processObject(Object obj, Set<String> includeFields, Set<String> excludeFields, String fieldPath) {
        if (obj == null) {
            return null;
        }
        
        // 如果是字符串，直接判断是否为Base64编码并解码
        if (obj instanceof String) {
            // 如果指定了包含字段且当前字段不在包含列表中，则不处理
            if (!includeFields.isEmpty() && !shouldProcessField(fieldPath, includeFields)) {
                return obj;
            }
            
            // 如果当前字段在排除列表中，则不处理
            if (includeFields.isEmpty() && shouldExcludeField(fieldPath, excludeFields)) {
                return obj;
            }
            
            String str = (String) obj;
            if (isBase64Encoded(str)) {
                return DecodeUtil.decode(str);
            }
            return obj;
        }
        
        // 如果是集合类型，处理集合中的每个元素
        if (obj instanceof Collection) {
            Collection collection = (Collection) obj;
            List<Object> newList = new ArrayList<>();
            int index = 0;
            for (Object item : collection) {
                // 为集合元素构建路径，例如 users[0], users[1]
                String itemPath = fieldPath.isEmpty() ? "[" + index + "]" : fieldPath + "[" + index + "]";
                newList.add(processObject(item, includeFields, excludeFields, itemPath));
                index++;
            }
            return newList;
        }
        
        // 如果是数组类型，处理数组中的每个元素
        if (obj.getClass().isArray() && obj.getClass().getComponentType() != null && !obj.getClass().getComponentType().isPrimitive()) {
            Object[] array = (Object[]) obj;
            for (int i = 0; i < array.length; i++) {
                // 为数组元素构建路径
                String itemPath = fieldPath.isEmpty() ? "[" + i + "]" : fieldPath + "[" + i + "]";
                array[i] = processObject(array[i], includeFields, excludeFields, itemPath);
            }
            return obj;
        }
        
        // 处理普通对象的字段
        Class<?> clazz = obj.getClass();
        // 跳过基本类型、JDK内置类型等
        if (clazz.isPrimitive() || clazz.getName().startsWith("java.") || clazz.getName().startsWith("javax.")) {
            return obj;
        }
        
        try {
            // 获取所有字段，包括私有字段
            Field[] fields = clazz.getDeclaredFields();
            for (Field field : fields) {
                field.setAccessible(true);
                String currentFieldPath = fieldPath.isEmpty() ? field.getName() : fieldPath + "." + field.getName();
                
                // 判断是否需要处理该字段
                boolean shouldProcess = true;
                if (!includeFields.isEmpty()) {
                    shouldProcess = shouldProcessField(currentFieldPath, includeFields);
                } else if (!excludeFields.isEmpty()) {
                    shouldProcess = !shouldExcludeField(currentFieldPath, excludeFields);
                }
                
                if (shouldProcess) {
                    Object fieldValue = field.get(obj);
                    if (fieldValue != null) {
                        // 递归处理字段值
                        Object processedValue = processObject(fieldValue, includeFields, excludeFields, currentFieldPath);
                        if (processedValue != fieldValue) {
                            field.set(obj, processedValue);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("处理对象字段时出错: {}", e.getMessage());
        }
        
        return obj;
    }
    
    /**
     * 判断是否应该处理该字段（基于includeFields）
     * 
     * @param fieldPath 字段路径
     * @param includeFields 包含的字段集合
     * @return 是否应该处理
     */
    private boolean shouldProcessField(String fieldPath, Set<String> includeFields) {
        if (includeFields.isEmpty()) {
            return true;
        }
        
        // 检查完整路径匹配
        if (includeFields.contains(fieldPath)) {
            return true;
        }
        for (String includeField : includeFields) {
            if (includeField.contains(".")) {
                // 将 includeField 中的点转换为匹配任意数组索引的正则表达式
                String regex = includeField.replace(".", "\\.[^.]*"); // 将 . 转换为 \.[^.]*
                regex = "^" + regex + "$";

                if (Pattern.matches(regex, fieldPath)) {
                    return true;
                }
            }
        }
        // 检查字段名匹配（不考虑路径）
        String fieldName = fieldPath.contains(".") ? 
                fieldPath.substring(fieldPath.lastIndexOf(".") + 1) : fieldPath;
        if (fieldName.contains("[")) {
            fieldName = fieldName.substring(0, fieldName.indexOf("["));
        }
        return includeFields.contains(fieldName);
    }
    
    /**
     * 判断是否应该排除该字段（基于excludeFields）
     * 
     * @param fieldPath 字段路径
     * @param excludeFields 排除的字段集合
     * @return 是否应该排除
     */
    private boolean shouldExcludeField(String fieldPath, Set<String> excludeFields) {
        if (excludeFields.isEmpty()) {
            return false;
        }
        
        // 检查完整路径匹配
        if (excludeFields.contains(fieldPath)) {
            return true;
        }

        for (String excludeField : excludeFields) {
            if (excludeField.contains(".")) {
                // 将 excludeField 中的点转换为匹配任意数组索引的正则表达式
                String regex = excludeField.replace(".", "\\.[^.]*"); // 将 . 转换为 \.[^.]*
                regex = "^" + regex + "$";

                if (Pattern.matches(regex, fieldPath)) {
                    return true;
                }
            }
        }

        // 检查字段名匹配（不考虑路径）
        String fieldName = fieldPath.contains(".") ? 
                fieldPath.substring(fieldPath.lastIndexOf(".") + 1) : fieldPath;
        if (fieldName.contains("[")) {
            fieldName = fieldName.substring(0, fieldName.indexOf("["));
        }
        return excludeFields.contains(fieldName);
    }
    
    /**
     * 判断字符串是否为Base64编码
     * 
     * @param str 需要判断的字符串
     * @return 是否为Base64编码
     */
    private boolean isBase64Encoded(String str) {
        if (str == null || str.trim().isEmpty()) {
            return false;
        }
        
        // 首先使用正则表达式进行初步判断
        if (!BASE64_PATTERN.matcher(str).matches()) {
            return false;
        }
        
        // 尝试解码，如果能成功解码则认为是Base64编码
        try {
            Base64.getDecoder().decode(str);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}