package com.anyview.scheme.service.excel.knowledgepoint.receiver;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.anyview.entity.Chapter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 章读取对象
 * 继承Chapter，给属性添加读取excel的注解
 * @author nbzw
 * @date 2021-10-03 10:42
 */

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class ChapterReceiver extends Chapter {

    @ExcelIgnore
    private Long id;
    /** 章的编号 */
    @ExcelProperty(index = 0)
    private String number;
    /** 章的名称 */
    @ExcelProperty(index = 1)
    private String name;
    /** 章的概述 */
    @ExcelProperty(index = 3)
    private String summarize;
    /** 章的别名 */
    @ExcelProperty(index = 4)
    private String anotherName;
    /** 要求掌握程度 */
    @ExcelProperty(index = 5)
    private Integer requiredOfMastery;
    /** 难度 */
    @ExcelProperty(index = 6)
    private Integer degreeOfDifficulty;
    /** 备注 */
    @ExcelProperty(index = 7)
    private String remark;
}
