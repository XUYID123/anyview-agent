package com.anyview.exercise.service.score.grader.factorgrader;

public abstract class BaseFactorGrader<T extends Number> {

    protected T max;
    protected T min;
    protected float highScore;
    protected float lowScore;

    /**
     * 评分
     * @param x 待评分的值
     * @return 分数
     */
    abstract public float score(T x);
}
