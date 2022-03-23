package com.anyview.gdb.utils.debugger.core.dto.dataProcessing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author :ShallCanyon
 * @created: 2021-11-4
 * @Description: 用于保存对应type的可视化表数据的变量结构
 */
public class VisualVariate {
    /** 变量类型 */
    private String type;
    /** 可视化变量名 */
    private List<String> typeName = new ArrayList<>();
    /** 可视化数据域 */
    private List<String> data = new ArrayList<>();
    /** 可视化指针域 */
    private List<String> pointers = new ArrayList<>();
    /** 数据域长度变量名 */
    private Map<String, String> sizeName = new HashMap<>();
    /** 备注 */
    private String comment;

    public void setType(String type) {
        this.type = type;
    }

    public String getType() {
        return type;
    }

    public void setTypeName(List<String> typeName) {
        this.typeName = typeName;
    }

    public List<String>  getTypeName() {
        return typeName;
    }

    public void setData(List<String> data) {
        this.data = data;
    }

    public List<String> getData() {
        return data;
    }

    public void setPointers(List<String> pointers) {
        this.pointers = pointers;
    }

    public List<String> getPointers() {
        return pointers;
    }

    public void setSizeName(Map<String, String> sizeName) {
        this.sizeName = sizeName;
    }

    public Map<String, String> getSizeName() {
        return sizeName;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getComment() {
        return comment;
    }
}
