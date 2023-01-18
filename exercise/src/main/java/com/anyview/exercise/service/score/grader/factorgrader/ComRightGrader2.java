package com.anyview.exercise.service.score.grader.factorgrader;

import com.anyview.exercise.util.ExerciseHelper;

import java.util.Objects;

/**
 * 编译正确评分
 */
public class ComRightGrader2 {

    private int max = 0;

    private int min = Integer.MAX_VALUE;

    private float highScore;

    private float lowScore;

    public void compare(Integer x) {
        x = ExerciseHelper.parseIfNull(x, 0);
        max = Math.max(max, x);
        min = Math.min(min, x);
    }

    public ComRightGrader2(float highScore, float lowScore) {
        this.highScore = highScore;
        this.lowScore = lowScore;
    }


    public float scorePass(Integer x) {
            /*
            这里有多种情况：
            1、x是null或者0，则最低分（题目通过了应该不会null和0才对吧？）
            2、max != min，则cr越小，分越高（少次编译就通过了题目）
            3、max == min，则最高分（只有1个人，或者全部人都一样）
             */
        if (x == null || x == 0) {
            return lowScore;
        }
        if (Objects.equals(max, min)) {
            return highScore;
        }
        return highScore - ((highScore - lowScore) * (x - min) / (max - min));
    }


    public float scoreUnPass(Integer x) {
            /*
            这里有多种情况：
            1、cr是null，则最低分（没有编译正确过）
            2、max != min，则x越大，分越高（正确越多，分越高）
            3、max == min，则最高分（只有1个人，或者全部人都一样）
             */
        if (x == null || x == 0) {
            return lowScore;
        }
        if (Objects.equals(max, min)) {
            return highScore;
        }
        return highScore - ((highScore - lowScore) * (max - x) / (max - min));
    }

}
