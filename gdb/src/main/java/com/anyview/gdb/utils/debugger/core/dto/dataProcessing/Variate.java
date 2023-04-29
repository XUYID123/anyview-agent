package com.anyview.gdb.utils.debugger.core.dto.dataProcessing;

import java.io.Serializable;

/**
 * 局部变量存储结构
 * @author unknown
 */
public class Variate<T> implements Serializable {

    /**
     * 变量名称
     */
    private String name = "";

    /**
    * 变量类型
    */
    private String type = "";

    /**
     * 变量的值（简单类型的值或复杂对象的地址）
     */
    private String value = "";

    /**
     * 变量的值所指向的复杂对象
     */
    private T innerObj = null;

    /**
     * 变量占用的空间
     */
    private Integer capacity = 0;

    /**
     * 变量是否为引用变量，0为非引用变量，1为引用变量
     * 2也为引用变量，说明此时第二次解析此变量以及子变量
     */
    private Integer isCite=0;

    public Integer getIsCite() {
        return isCite;
    }

    public void setIsCite(Integer isCite) {
        this.isCite = isCite;
    }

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

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    @Override
    public String toString() {
        return "Variate{" +
                "name='" + name + '\'' +
                ", type='" + type + '\'' +
                ", value='" + value + '\'' +
                ", innerObj=" + innerObj +
                ", capacity=" + capacity +
                ", isCite=" + isCite +
                '}';
    }
}
