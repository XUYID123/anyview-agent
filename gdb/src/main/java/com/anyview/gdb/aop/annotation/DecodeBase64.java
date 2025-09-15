package com.anyview.gdb.aop.annotation;

import java.lang.annotation.*;

/**
 * Base64解码注解
 * 用于Controller层方法，自动检查参数中的所有字段
 * 如果字段是Base64编码，则进行解码并替换原值
 * 
 * @author zg
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@Documented
public @interface DecodeBase64 {
    /**
     * 指定需要处理的字段名称列表
     * 例如：{"field1", "field2"}，处理所有参数中的field1和field2
     * {"arg1.field1", "arg2.field2"}，处理第一个参数中的field1和第二个参数中的field2
     * 如果为空数组，则处理所有字段
     * 如果指定了字段，则只处理这些字段
     * 优先级高于excludeFields
     */
    String[] includeFields() default {};
    
    /**
     * 指定需要排除的字段名称列表
     * 如果includeFields不为空，则此参数无效
     */
    String[] excludeFields() default {};
}