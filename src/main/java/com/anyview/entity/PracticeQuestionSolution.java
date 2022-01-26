package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 练习题的解析Do
 * @author fzw
 * @date 2021-10-31 19:30
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionSolution implements AnyviewEntity {

    private Long id;

    /** 解析内容 */
    private String solutionContent;

    /** 选择题答案 */
    private List<Boolean> optionSolution;

    /** 选择题答案的json格式 */
    private String optionSolutionJson;

    /** 练习题id */
    private Long practiceQuestionId;
}
