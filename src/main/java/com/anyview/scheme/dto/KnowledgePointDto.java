package com.anyview.scheme.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * @author dada
 * @date 2020/12/3-14:56
 */
@Data
public class KnowledgePointDto {

    /** 知识点id */
    private Long id;

    /** 知识点编号 */
    private String number;

    /** 知识点名称*/
    private String name;

    /** 课程名 */
    private String courseName;

    /** 章名 */
    private String chapterName;

    /** 小节名 */
    private String sectionName;

}
