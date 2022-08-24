package com.anyview.exercise.service.score.grader.factorgrader;

import com.anyview.entity.Exercise;
import com.anyview.exercise.util.ExerciseHelper;

import java.util.List;
import java.util.Objects;

public class ComErrorGrader extends BaseFactorGrader<Integer> {

    public static ComErrorGrader setup(List<Exercise> list, float highScore, float lowScore) {
            /*
            ComError：
            1、存在null，当作0
            2、>=0的正常值，进行统计
             */

        int max = 0, min = Integer.MAX_VALUE, x;

        for (Exercise exercise : list) {
            x = ExerciseHelper.parseIfNull(exercise.getCmpErrorCount(), 0);
            max = Math.max(max, x);
            min = Math.min(min, x);
        }

        ComErrorGrader comError = new ComErrorGrader();
        comError.max = max;
        comError.min = min;
        comError.highScore = highScore;
        comError.lowScore = lowScore;
        return comError;
    }

    @Override
    public float score(Integer x) {
        /*
            这里有多种情况：
            1、x是null，则当作0
            2、max != min，则x越小，分越高（出错少）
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
}
