package com.anyview.scheme.service.excel.knowledgepoint.receiver;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.anyview.entity.KnowledgePointRelation;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 知识点关系接收对象
 * @author fzw
 * @date 2021-11-23 15:35
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class KnowledgePointRelationReceiver extends KnowledgePointRelation {

    /** 知识点number */
    @ExcelIgnore
    private Long id;

    /** 需要先学的知识点number */
    @ExcelIgnore
    private Long beforeLearnId;

    /** 需要先学的知识点number */
    @ExcelIgnore
    private String beforeLearnNumber;

    /** 知识点number */
    @ExcelProperty(index = 0)
    private String number;

    @ExcelProperty(index = 1)
    private String name;

    /** 需要先学的知识点集合，使用,分割*/
    @ExcelProperty(index = 2)
    private String beforeLearnNumbers;


}
