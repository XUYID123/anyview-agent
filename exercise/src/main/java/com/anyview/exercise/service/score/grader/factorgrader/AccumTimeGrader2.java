package com.anyview.exercise.service.score.grader.factorgrader;

import com.anyview.exercise.util.ExerciseHelper;

import java.util.Objects;

public class AccumTimeGrader2 {

    private long max = 0;

    private long min = Long.MAX_VALUE;

    private float highScore;

    private float lowScore;

    public void compare(Long x){
        x = ExerciseHelper.parseIfNull(x, 0L);
        max = Math.max(max, x);
        min = Math.min(min, x);
    }

    public  AccumTimeGrader2(float highScore, float lowScore) {
        this.highScore = highScore;
        this.lowScore = lowScore;
    }

    public float score(Long x) {
        /*
            这里有多种情况：
            1、x是null，则当作0
            2、max != min，则x越小，分越高（使用时间少）
            3、max == min，则最高分（只有1个人，或者全部人都一样）
             */
        if (x == null) {
            return highScore;
        }
        if (Objects.equals(max, min)) {
            return highScore;
        }
        return highScore - ((highScore - lowScore) * (x - min) / (max - min));
    }
}
