package com.anyview.exercise.service.score.grader.factorgrader;

import com.anyview.entity.Exercise;
import com.anyview.exercise.util.ExerciseHelper;

import java.util.List;
import java.util.Objects;

/**
 * 编译正确评分
 */
public abstract class ComRightGrader extends BaseFactorGrader<Integer> {

    public static ComRightGrader setupPass(List<Exercise> list, float highScore, float lowScore) {
        return new ComRightPassGrader(list, highScore, lowScore);
    }

    public static ComRightGrader setupNoPass(List<Exercise> list, float highScore, float lowScore) {
        return new ComRightNoPassGrader(list, highScore, lowScore);
    }


    private static class ComRightPassGrader extends ComRightGrader {
        public ComRightPassGrader(List<Exercise> list, float highScore, float lowScore) {
            /*
            ComRightPass：
            1、存在null或者0的非法值，则忽略，在具体给分时加以判断，单独给分
            2、>=1的正常值，进行统计
             */

            int max = 0, min = Integer.MAX_VALUE, x;

            for (Exercise exercise : list) {
                x = ExerciseHelper.parseIfNull(exercise.getCmpRightCount(), 0);
                if (x == 0) {
                    continue;
                }
                max = Math.max(max, x);
                min = Math.min(min, x);
            }

            this.max = max;
            this.min = min;
            this.highScore = highScore;
            this.lowScore = lowScore;
        }

        @Override
        public float score(Integer x) {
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
    }


    private static class ComRightNoPassGrader extends ComRightGrader {
        public ComRightNoPassGrader(List<Exercise> list, float highScore, float lowScore) {
            /*
            ComRightNoPass：
            1、存在null，则当作0
            2、>=0的正常值
             */

            int max = 0, min = Integer.MAX_VALUE, x;

            for (Exercise exercise : list) {
                x = ExerciseHelper.parseIfNull(exercise.getCmpRightCount(), 0);
                max = Math.max(max, x);
                min = Math.min(min, x);
            }

            this.max = max;
            this.min = min;
            this.highScore = highScore;
            this.lowScore = lowScore;
        }

        @Override
        public float score(Integer x) {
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
}
