package com.anyview.scheme.service.excel.knowledgepoint.receiver;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.anyview.entity.KnowledgePoint;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 知识点读取对象
 * 继承KnowledgePoint，给属性添加读取excel的注解
 * @author nbzw
 * @date 2021-10-03 10:52
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class KnowledgePointReceiver extends KnowledgePoint {

    @ExcelIgnore
    private Long id;
    /** 知识点编号 */
    @ExcelProperty(index = 0)
    private String number;
    /** 知识点名称 */
    @ExcelProperty(index = 1)
    private String name;
    /** 知识点所属节id */
    @ExcelProperty(index = 4)
    private String sectionNumber;
    /** 知识点定义 */
    @ExcelProperty(index = 5)
    private String definition;
    /** 知识点别名 */
    @ExcelProperty(index = 6)
    private String anotherName;
    /** 知识点要求掌握程度 */
    @ExcelProperty(index = 7)
    private Integer requiredOfMastery;
    /** 知识点难度等级 */
    @ExcelProperty(index = 8)
    private Integer degreeOfDifficulty;
    /** 知识点备注 */
    @ExcelProperty(index = 10)
    private String remark;

}