package com.anyview.gdb.utils.debugger.core.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ShallCanyon
 * @Date 2021/11/30
 * @Description 用于在Debugger-SDK内传输可视化表数据的数据结构
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class VisualData {
    /** 变量类型 */
    private String type;

    /** 可视化变量名 */
    private String typeName;

    /** 数据域 */
    private String data;

    /** 指针域 */
    private String pointer;

    /** 数据域长度变量名 */
    private String sizeName;

    /** 备注 */
    private String comment;

    public VisualData(Integer languageId, String type, String data, String pointer, String sizeName, String typeName, String comment) {
        this.type = type;
        this.data = data;
        this.pointer = pointer;
        this.sizeName = sizeName;
        this.typeName = typeName;
    }
}
