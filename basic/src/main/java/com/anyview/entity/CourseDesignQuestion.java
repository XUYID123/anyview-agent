package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author 王子晴
 * @create 2023-10-16-19:05
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CourseDesignQuestion extends MultiRoleControllable {
    private Integer id;
    /** 题库id **/
    private Integer bankId;
    /** 题目名称 **/
    private String name;
    /** 章节 **/
    private Integer chapter;
    /**
     * 1:  C
     * 2：C++
     * 3：Python
     * 4：Java
     * 5：JavaScript
     * 6：C#
     */
    private Integer language;
    /** 公开级别 **/
    private Integer publicLevel;
    private Integer difficulty;
    private Integer createPersonId;
    private Integer createPersonRoleId;
    private Date createTime;
    private Integer updatePersonId;
    private Integer updatePersonRoleId;
    private Date updateTime;
    /** 题目类型 **/
    private Integer type;
    /** 备注 **/
    private String remark;
    /** 题目描述 **/
    private String subject;
    /** 题目内容，其实在lab中仅存文件 **/
    private String questionContent;
    /** 是否被选中 */
    private Boolean selected;
    /**
     * 所关联的知识点的名字和编号 用于写入excel
     */
    private String numberAndNameOfKnowledgePoints;
    /** schemecontent中题目分数 */
    private Float score;
    /** 所属题库名称 */
    private String questionBankName;
    /** 所有关联的scheme名称 */
    private String schemeNames;
    /** 所有关联的知识点名称 */
    private String knowledgePointNames;
    
}
