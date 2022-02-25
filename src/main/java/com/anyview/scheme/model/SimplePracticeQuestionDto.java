package com.anyview.scheme.model;

import com.anyview.entity.ContentPart;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.base.MultiRoleControllable;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 简单练习题dto
 * 在教师立即添加题目时使用，或者教师在练习题中修改题目那里使用
 * 无需公开学校
 * 无需章节
 * 无需题库id
 * @author fzw
 * @date 2022-02-24 22:35
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SimplePracticeQuestionDto extends MultiRoleControllable {

    private Long id;

    /** 难度 */
    private Integer difficulty;

    /** 题库简介 */
    private String remark;

    /** 题目编号 */
    private String name;

    /** 题干内容 */
    private String questionStem;

    /** 选项json内容 */
    private List<List<ContentPart>> options;

    @JsonIgnore
    private String optionsJson;

    /** 题目类型 1单选 2表示多选 3表示填空 */
    private Integer type;

    @JsonIgnore
    private String optionSolutionJson;

    /** 选择题答案 */
    private List<Boolean> optionSolution;

    /** 解析内容 */
    private String solutionContent;

    /** 练习题 id*/
    private Long practiceId;


    /** 练习题所关联的知识点 */
    private List<KnowledgePoint> knowledgePoints;
}
