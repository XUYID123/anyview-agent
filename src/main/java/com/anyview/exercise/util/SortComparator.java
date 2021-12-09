package com.anyview.exercise.util;

import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.text.Collator;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

/**
 * 做题数据排序的Comparator
 *      （1）指定属性名排序
 *      （2）已有类型：见下方枚举类Type
 *      （2）如果没有对应类型，自行
 *          a、在枚举类里添加
 *          b、在compare(Object v1, Object v2, String fieldType)里添加判断
 *
 * @author xql
 * @date 2021.5.15
 */
@Slf4j
public class SortComparator implements Comparator<Object> {

    /**
     * 根据sortPropertyName获取的需要排序的属性
     */
    private Field field;

    /**
     * 是否降序
     */
    private boolean desc;


    /**
     * 中文比较
     */
    private static Collator collator = Collator.getInstance(Locale.SIMPLIFIED_CHINESE);

    /**
     * 属性类型的枚举
     */
    private enum Type {

        // 字符串
        STRING("class " + String.class.getName()),

        // int
        INT("class " + int.class.getName()),

        // Integer
        INTEGER("class " + Integer.class.getName()),

        // long
        LONG("class " + long.class.getName()),

        // Long
        LONG_BIG("class " + Long.class.getName()),

        // float
        FLOAT("class " + float.class.getName()),

        // Float
        FLOAT_BIG("class " + Float.class.getName()),

        // double
        DOUBLE("class " + double.class.getName()),

        // Double
        DOUBLE_BIG("class " + Double.class.getName()),

        // Date
        DATE("class " + Date.class.getName());

        private final String value;

        Type(String value) {
            this.value = value;
        }

        String getValue() {
            return this.value;
        }

    }


    @Override
    public int compare(Object o1, Object o2) {

        int result = 0;

        // 暴力反射
        field.setAccessible(true);

        try {

            Object v1 = field.get(o1);

            Object v2 = field.get(o2);

            // 判空，默认null比其他值小
            if (Objects.isNull(v1) && Objects.nonNull(v2)) {

                result = desc ? 1 : -1;

            } else if (Objects.isNull(v2) && Objects.nonNull(v1)) {

                result = desc ? -1 : 1;

            } else if (Objects.nonNull(v1)) {

                String fieldType = field.getGenericType().toString();

                result = compare(v1, v2, fieldType);

            }

        } catch (IllegalAccessException e) {

            log.error(e.getMessage());

        }

        return result;

    }

    /**
     * 构造器
     * @param cla 需要排序的类
     * @param sortPropertyName 排序名，忽略大小写，最好跟属性名完全一致
     * @param sortRule 排序规则
     * @param defaultPropertyName 默认排序名，当排序名为空时使用
     * @param <T> 泛形
     */
    public <T> SortComparator(Class<T> cla,
                              String sortPropertyName,
                              String sortRule,
                              String defaultPropertyName)
    {

        // 指定默认属性
        if (Objects.isNull(sortPropertyName) || sortPropertyName.length() == 0) {

            sortPropertyName = defaultPropertyName;

        }

        Field[] fields = cla.getDeclaredFields();

        // 属性配对
        for (Field field : fields) {

            String fieldName = field.getName();

            if (fieldName.equals(sortPropertyName)) {

                this.field = field;
                break;

            }

        }

        this.desc = "desc".equalsIgnoreCase(sortRule);
    }

    /**
     * 构造器
     * @param cla 集合里的对象的类
     * @param sortPropertyName 排序的依据字段名, 非空
     * @param sortRule 排序的规则 asc或desc
     * @param <T> 泛型
     */
    public <T> SortComparator(Class<T> cla, String sortPropertyName, String sortRule) {
        this(cla, sortPropertyName, sortRule, sortPropertyName);
    }

    /**
     * 构造器
     * -- 默认升序asc
     * @param cla 集合里的对象的类
     * @param sortPropertyName 排序的依据字段名, 非空
     * @param <T> 泛型
     */
    public <T> SortComparator(Class<T> cla, String sortPropertyName) {
        this(cla, sortPropertyName, "ASC", sortPropertyName);
    }


    /**
     * 根据属性名对比v1，v2
     * @param v1 值1
     * @param v2 值2
     * @param fieldType 属性名
     * @return 比较结果
     */
    private int compare(Object v1, Object v2, String fieldType) {

        int result;

        if (Type.STRING.getValue().equals(fieldType)) {

            result = collator.compare(v1, v2);

        } else if (Type.INT.getValue().equals(fieldType)) {

            result = (int) v1 - (int) v2;

        } else if (Type.INTEGER.getValue().equals(fieldType)) {

            result = Integer.compare((Integer) v1, (Integer) v2);

        } else if (Type.LONG.getValue().equals(fieldType)) {

            result = Long.compare((long) v1, (long) v2);

        } else if (Type.LONG_BIG.getValue().equals(fieldType)) {

            result = Long.compare((Long) v1, (Long) v2);

        } else if (Type.FLOAT.getValue().equals(fieldType)) {

            result = Float.compare((float) v1, (float) v2);

        } else if (Type.FLOAT_BIG.getValue().equals(fieldType)) {

            result = Float.compare((Float) v1, (Float) v2);

        } else if (Type.DOUBLE.getValue().equals(fieldType)) {

            result = Double.compare((double) v1, (double) v2);

        } else if (Type.DOUBLE_BIG.getValue().equals(fieldType)) {

            result = Double.compare((Double) v1, (Double) v2);

        } else if (Type.DATE.getValue().equals(fieldType)) {

            Date date1 = (Date) v1;
            Date date2 = (Date) v2;
            result = date1.compareTo(date2);

        } else {

            result = 0;

        }

        return desc ? -result : result;
    }

}
