package com.anyview.scheme.service.excel.knowledgepoint.receiver;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.anyview.entity.Section;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 节读取对象
 * 继承Section，给属性添加读取excel的注解
 * @author nbzw
 * @date 2021-10-03 11:00
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class SectionReceiver extends Section {

    @ExcelIgnore
    private Long id;
    /** 节的编号 */
    @ExcelProperty(index = 0)
    private String number;
    /** 节的名字 */
    @ExcelProperty(index = 1)
    private String name;
    /** 所属章的number */
    @ExcelProperty(index = 3)
    private String chapterNumber;
    /** 概述 */
    @ExcelProperty(index = 4)
    private String summarize;
    /** 别名 */
    @ExcelProperty(index = 5)
    private String anotherName;
    /** 要求掌握程度 */
    @ExcelProperty(index = 6)
    private Integer requiredOfMastery;
    /** 难度 */
    @ExcelProperty(index = 7)
    private Integer degreeOfDifficulty;
    /** 备注 */
    @ExcelProperty(index = 8)
    private String remark;
}