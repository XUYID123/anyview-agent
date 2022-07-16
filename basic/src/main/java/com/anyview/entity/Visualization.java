package com.anyview.entity;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.poi.hsmf.MAPIMessage;

import javax.validation.constraints.NotNull;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class Visualization implements  AnyviewEntity {
    /** 主键ID */
    @ExcelIgnore
    private Integer id;

    /** 所属语言id */
    @ExcelProperty(index = 0,value ="语言")
    private Integer languageId;

    /** 变量类型 */
    @ExcelProperty(index = 1,value ="变量类型")
    private String type;

    /** 可视化变量名 */
    @ExcelProperty(index = 2,value ="可视化变量名")
    private String typeName;

    /** 数据域 */
    @ExcelProperty(index =3,value ="可视化数据域")
    private String data;

    /** 指针域 */
    @ExcelProperty(index = 4,value ="可视化指针域")
    private String pointer;

    /** 数据域长度变量名 */
    @ExcelProperty(index = 5,value ="数据域长度变量名")
    private String sizeName;

    /** 备注 */
    @ExcelProperty(index = 6,value ="备注")
    private String comment;

    public Visualization(Integer languageId, String type, String data, String pointer, String sizeName, String typeName, String comment) {
        this.languageId = languageId;
        this.type = type;
        this.data = data;
        this.pointer = pointer;
        this.sizeName = sizeName;
        this.typeName = typeName;
        this.comment = comment;
    }
}
