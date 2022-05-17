package com.anyview.entity;

import com.anyview.dto.FileDto;
import com.anyview.entity.base.MultiRoleControllable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 实验题目
 * @author fzw
 * @date 2022-05-09 16:07
 */

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabQuestion extends MultiRoleControllable {


    /** ID */
    private Long id;

    /** 题目名称 */
    private String name;

    /** 章节 */
    private Integer chapter;

    /** 公开级别 */
    private Integer publicLevel;

    /** 难度 */
    private Integer difficulty;

    /** 题目类型 */
    private Integer type;

    /** 编程语言类型 */
    private Integer language;

    /** 题目介绍 */
    private String remark;

    /** 课前预习内容 */
    private String beforeClass;

    /** 课堂练习内容 */
    private String onClass;

    /** 课后复习内容 */
    private String afterClass;

    /** 实验题目内容 */
    private String subject;

    /** 题库ID */
    private Long bankId;

    /** 文件内容的xml */
    private String questionContent;

    /** 所属题库名称 */
    private String questionBankName;

    /** 所有关联的scheme名称 */
    private String schemeNames;

    /** 是否被选中 */
    private Boolean selected;

}
