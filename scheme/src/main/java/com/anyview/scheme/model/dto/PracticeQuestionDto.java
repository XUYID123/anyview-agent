package com.anyview.scheme.model.dto;

import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.PracticeQuestion;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 返回练习题的详细信息
 * @author fzw
 * @date 2021-11-14 14:48
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionDto extends PracticeQuestion {


    /** 练习题所关联的知识点 */
    private List<KnowledgePoint> knowledgePoints;

    /** 公开的学校id */
    private List<Long> specificSchoolIds;

    /** 公开的学校 */
    private List<String> specificSchools;

    @JsonIgnore
    private String optionSolutionJson;

    /** 选择题答案 */
    private List<Boolean> optionSolution;

   /** 解析内容 */
    private String solutionContent;

    /** 知识点集合名称 */
    private List<String> knowledgePointNames;


    private Long practiceId;

    /** 实验题id */
    private Long labQuestionId;

    /** 实验题中练习题的分数 */
    private Double point;

    /** 实验题中练习题的顺序 */
    private Integer order;

    /** 练习题截至时间 */
    private Date finishTime;

    /** 可用的题号 */
    private List<Integer> availableNums;
}
