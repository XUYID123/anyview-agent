package com.anyview.entity;

import com.alibaba.excel.annotation.ExcelIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识点关系
 * @author fzw
 * @date 2021-11-23 15:27
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class KnowledgePointRelation {

    /** 知识点number */
    @ExcelIgnore
    private Long afterLearnId;

    /** 需要先学的知识点number */
    @ExcelIgnore
    private Long beforeLearnId;
}
