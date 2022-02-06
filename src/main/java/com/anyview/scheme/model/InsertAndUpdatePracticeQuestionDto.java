package com.anyview.scheme.model;

import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionSolution;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 添加和更新PracticeQuestion时的dto
 * @author fzw
 * @date 2021-11-13 19:57
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class InsertAndUpdatePracticeQuestionDto {

    /** 练习题答案 */
    private PracticeQuestionSolution solution;

    /** 关联知识点 */
    private List<Long> knowledgePointIds;

    private PracticeQuestion practiceQuestion;

    /** 公开的学校 */
    private Long[] schoolIds;
}
