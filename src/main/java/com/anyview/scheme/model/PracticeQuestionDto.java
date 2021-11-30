package com.anyview.scheme.model;

import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionSolution;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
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
public class PracticeQuestionDto {

    private PracticeQuestion practiceQuestion;

    /** 练习题所关联的知识点 */
    private List<KnowledgePoint> knowledgePoints;

    /** 练习题答案 */
    private PracticeQuestionSolution solution;

    /** 公开的学校 */
    private List<String> publicSchools;
}
