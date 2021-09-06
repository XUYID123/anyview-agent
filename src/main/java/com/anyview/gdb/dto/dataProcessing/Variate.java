package com.anyview.gdb.dto.dataProcessing;

import java.io.Serializable;

/**
 * 局部变量存储结构
 */
public class Variate<T> implements Serializable {

    private String name = "";//变量名称

    private String type = "";//变量类型

    private String value = "";//变量的值（简单类型的值或复杂对象的地址）

    private T innerObj = null;//变量的值所指向的复杂对象


    public void setName(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getType() {
        return type;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public void setInnerObj(T innerObj) {
        this.innerObj = innerObj;
    }

    public T getInnerObj() {
        return innerObj;
    }
}
