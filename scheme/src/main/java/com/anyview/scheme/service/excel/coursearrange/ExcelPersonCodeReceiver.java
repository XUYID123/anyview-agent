package com.anyview.scheme.service.excel.coursearrange;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author cjm
 * @date 2024-01-18 13:08
 * 导出 CodeVersion_person.xlsx 的 receiver
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExcelPersonCodeReceiver {

    /**
     * 题目编号
     */
    @ExcelProperty(value = "题目编号", index = 0)
    @ColumnWidth(17)
    private String questionNumber;

    /**
     * 版本号
     */
    @ExcelProperty(value = "版本号", index = 1)
    @ColumnWidth(17)
    private Long versionId;

    /**
     * 代码
     */
    @ExcelProperty(value = "代码", index = 2)
    @ColumnWidth(17)
    private String code;

    /**
     * 保存时间
     */
    @ExcelProperty(value = "保存时间", index = 3)
    @ColumnWidth(17)
    @DateTimeFormat("yyyy/MM/dd HH:mm")
    private Date saveTime;

    /**
     * 是否通过
     */
    @ExcelProperty(value = "是否通过", index = 4)
    @ColumnWidth(17)
    private String isPassed;

    /**
     * 未通过的测试数据
     */
    @ExcelProperty(value = "未通过的测试数据", index = 5)
    @ColumnWidth(68)
    private String notPassedTestData;

    /**
     * 是否主动保存
     */
    @ExcelProperty(value = "是否主动保存", index = 6)
    @ColumnWidth(17)
    private String isActiveSave;

    /**
     * 题目id
     */
    @ExcelIgnore
    private Long questionId;

    /**
     * 学生编号
     * 用于填入表名
     */
    @ExcelIgnore
    private String stuNo;

    /**
     * 学生姓名
     * 用于填入表名
     */
    @ExcelIgnore
    private String StuName;

}
