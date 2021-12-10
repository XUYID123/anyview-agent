package com.anyview.scheme.model;

import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionSolution;
import com.anyview.entity.cotent.Option;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 返回练习题的详细信息
 * 先继承父类
 * @author fzw
 * @date 2021-11-14 14:48
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionDto extends PracticeQuestion {

    private Long id;

    /** 难度 */
    private Integer difficulty;

    /** 题库简介 */
    private String subject;

    /** 题目编号 */
    private String number;

    private Long chapterId;

    /** 题干内容 */
    private String questionStem;

    /** 选项json内容 */
    private List<Option> options;

    @JsonIgnore
    private String optionsJson;

    /** 题目类型 1单选 2表示多选 3表示填空 */
    private Integer type;

    /** 练习题库id */
    private Long practiceQuestionBankId;

    /** 公开等级 */
    private Integer publicLevel;


    /** 练习题所关联的知识点 */
    private List<KnowledgePoint> knowledgePoints;

    /** 练习题答案 */
    private PracticeQuestionSolution solution;

    /** 公开的学校 */
    private List<String> publicSchools;
}
