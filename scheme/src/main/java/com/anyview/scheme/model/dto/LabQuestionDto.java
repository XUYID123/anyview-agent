package com.anyview.scheme.model.dto;

import com.anyview.dto.FileDto;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.base.MultiRoleControllable;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * @author fzw
 * @date 2022-05-14 15:06
 */
@Data
public class LabQuestionDto extends MultiRoleControllable {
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

    /** 文件列表 */
    private List<FileDto> files;

    /** 公开学校 */
    private List<Long> schoolIds;

    /** 公开学校string */
    private String schoolIdsString;

    /** 关联知识点 */
    private List<KnowledgePoint> knowledgePointList;

    /** 公开的学校 */
    private List<String> specificSchools;

    /** 知识点集合名称 */
    private String knowledgePointNames;

    /** 文件内容的xml */
    private String questionContent;

    /** 关联的所有练习 */
    private List<PracticeQuestionDto> practiceQuestions;

    /** 作业表id */
    private Long schemeId;

    /** 所属题库名称 */
    private String questionBankName;

    /** 实验题截至时间 */
    private Date finishTime;

}
