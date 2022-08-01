package com.anyview.exercise.service.score.grader;

import com.anyview.entity.Exercise;

/**
 * 评分抽象类
 */
public abstract class BaseGrader {

    /**
     * 评分的最高分
     */
    protected float highScore;

    /**
     * 评分的最低分
     */
    protected float lowScore;

    /**
     * 评分
     * @param exercise 待评分做题
     * @return 分数
     */
    abstract public float score(Exercise exercise);
}
