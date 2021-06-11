package com.anyview.scheme.utils.question;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.anyview.dto.FileDto;
import com.anyview.entity.KnowledgePoint;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * @author dada
 * @date 2021/6/11-19:59
 * 接收Question{@link com.anyview.entity.Question}
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExcelQuestionReceiver {

    /** 题目名称 */
    @ExcelProperty(value = "题目名称",index = 0)
    @ColumnWidth(11)
    private String name;


    /** 简介 */
    @ExcelProperty(value = "简介",index = 1)
    @ColumnWidth(68)
    private String remark;

    /**
     * 知识点编号 + 知识点名，“；”分隔
     */
    @ExcelProperty(value = "知识点", index = 2)
    @ColumnWidth(68)
    private String knowledgePointNames;

    /** 难度 */
    @ExcelProperty(value = "难度", index = 3)
    private Integer difficulty;

    /** 题目类型 */
    @ExcelProperty(value = "题型", index = 4)
    private String type;

    /** 更新者 */
    @ExcelProperty(value = "更新者", index = 5)
    @ColumnWidth(11)
    private String updatedBy;

    /** 更新日期 */
    @ExcelProperty(value = "更新时间", index = 6)
    @ColumnWidth(17)
    @DateTimeFormat("yyyy/MM/dd HH:mm")
    private Date updatedDate;

    /** 章节 */
    @ExcelIgnore
    private Integer chapter;


}
