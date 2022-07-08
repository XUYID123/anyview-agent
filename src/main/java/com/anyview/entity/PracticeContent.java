package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 练习内容
 * 关联练习和练习题
 * @author fzw
 * @date 2021-11-13 14:52
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeContent {

    private Long id;

    private Long practiceId;

    private Long practiceQuestionId;

    /** 该题最大分值 */
    private Integer point;

    /** 题目顺序 **/
    private Integer order;

}
