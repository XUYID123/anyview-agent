package com.anyview.scheme.model.dto;

import com.anyview.dto.FileDto;
import com.anyview.entity.KnowledgePoint;
import lombok.Data;

import java.util.List;

/**
 * 编程题Dto
 * @author fzw
 * @date 2022-05-25 16:38
 */
@Data
public class QuestionDto {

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

    /** 备注 */
    private String remark;

    /** 是否递归 */
    private Integer isRecursion;

    /** 题库ID */
    private Long bankId;

    /** 题目内容 */
    private String content;

    /** 题目描述 , 对应Excel文件中Sheet: subject的内容 , 不再通过解析content属性获取 */
    private String subject;

    /** 题目的标准答案, 对应Stds.cpp文件的内容 , 不再通过解析content属性获取 */
    private String stdAnswer;

    /** 题目的学生答案模板 , 对应Excel文件中Sheet: head的内容 , 不再通过解析content属性获取 */
    private String stuAnswer;

    /**
     * 所属题库的名字
     */
    private String questionBankName;

    private String schemeNames;

    private String knowledgePointNames;

    private List<KnowledgePoint> knowledgePointList;

    private String specificSchools;

    /**文件内容*/
    private List<FileDto> files;

    /**
     * 接收知识点的名字和编号 用于写入excel
     */
    private String numberAndNameOfKnowledgePoints;

    /**
     *分数
     */
    private Float score;

    /** 是否被选中 */
    private Boolean selected;

    /** 题目公开学校的id字符串，逗号“,”做分割符*/
    private String schoolIdsString;

    /**公开学校id*/
    private List<Long> schoolIds;

    /** 是否清空代码库 */
    private Boolean isClear = Boolean.FALSE;

}
