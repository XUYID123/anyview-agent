package com.anyview.entity;

/**
 * 练习内容
 * 关联练习和练习题
 * @author fzw
 * @date 2021-11-13 14:52
 */
public class PracticeContent {

    private Long id;

    private Long practiceId;

    private Long practiceQuestionId;

    /** 该题最大分值 */
    private int point;
}
