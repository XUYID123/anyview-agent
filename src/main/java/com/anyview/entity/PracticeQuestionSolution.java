package com.anyview.entity;


import com.anyview.entity.cotent.ContentPart;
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
    private List<ContentPart> solutionContent;

    /** 答案内容json */
    private String solutionContentJson;

    /** 所属练习题id */
    private Long practiceQuestionId;
}
