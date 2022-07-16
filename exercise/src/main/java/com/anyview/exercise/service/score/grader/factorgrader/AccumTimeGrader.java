package com.anyview.exercise.service.score.grader.factorgrader;

import com.anyview.entity.Exercise;
import com.anyview.exercise.util.ExerciseHelper;

import java.util.List;
import java.util.Objects;

public class AccumTimeGrader extends BaseFactorGrader<Long> {
    public static AccumTimeGrader setup(List<Exercise> list, float highScore, float lowScore) {
            /*
            AccumTime：
            1、存在null，当作0
            2、>=0的正常值，进行统计
             */

        long max = 0, min = Long.MAX_VALUE, x;

        for (Exercise exercise : list) {
            x = ExerciseHelper.parseIfNull(exercise.getAccumTime(), 0L);
            max = Math.max(max, x);
            min = Math.min(min, x);
        }

        AccumTimeGrader accumTime = new AccumTimeGrader();
        accumTime.max = max;
        accumTime.min = min;
        accumTime.highScore = highScore;
        accumTime.lowScore = lowScore;
        return accumTime;
    }

    @Override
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
