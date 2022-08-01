package com.anyview.exercise.service.score.grader;

import com.anyview.entity.Exercise;
import com.anyview.exercise.service.score.grader.factorgrader.*;

import java.util.List;

/**
 * 过程分自动评分
 */
public abstract class ProcessGrader extends BaseGrader {

    protected ComRightGrader comRight;

    protected ComErrorGrader comError;

    protected RunRightGrader runRight;

    protected RunErrorGrader runError;

    protected AccumTimeGrader accumTime;

    public static ProcessGrader setupPass(List<Exercise> list, float highScore, float lowScore) {
        return new AutoProcessPass(list, highScore, lowScore);
    }

    public static ProcessGrader setupNoPass(List<Exercise> list, float highScore, float lowScore) {
        return new AutoProcessNoPass(list, highScore, lowScore);
    }


    /**
     * 通过的过程分：
     * 由 编译正确、错误，运行正确、错误，时长 决定
     */
    private static class AutoProcessPass extends ProcessGrader {
        @Override
        public float score(Exercise exercise) {
            // 对每个因子评分
            float cr = comRight.score(exercise.getCmpRightCount());
            float ce = comError.score(exercise.getCmpErrorCount());
            float rr = runRight.score(exercise.getRunRightCount());
            float re = runError.score(exercise.getRunErrCount());
            float at = accumTime.score(exercise.getAccumTime());
            // 平均值
            return (cr + ce + rr + re + at) / 5;
        }

        public AutoProcessPass(List<Exercise> list, float highScore, float lowScore) {
            this.highScore = highScore;
            this.lowScore = lowScore;
            // 建立因子评分器
            this.comRight = ComRightGrader.setupPass(list, highScore, lowScore);
            this.comError = ComErrorGrader.setup(list, highScore, lowScore);
            this.runRight = RunRightGrader.setupPass(list, highScore, lowScore);
            this.runError = RunErrorGrader.setup(list, highScore, lowScore);
            this.accumTime = AccumTimeGrader.setup(list, highScore, lowScore);
        }
    }

    /**
     * 未通过的过程分：
     * 由 编译正确、错误，运行正确、错误 决定
     */
    private static class AutoProcessNoPass extends ProcessGrader {
        @Override
        public float score(Exercise exercise) {
            // 对每个因子评分
            float cr = comRight.score(exercise.getCmpRightCount());
            float ce = comError.score(exercise.getCmpErrorCount());
            float rr = runRight.score(exercise.getRunRightCount());
            float re = runError.score(exercise.getRunErrCount());
            // 平均值
            return (cr + ce + rr + re) / 4;
        }

        public AutoProcessNoPass(List<Exercise> list, float highScore, float lowScore) {
            this.highScore = highScore;
            this.lowScore = lowScore;
            // 建立因子评分器
            this.comRight = ComRightGrader.setupNoPass(list, highScore, lowScore);
            this.comError = ComErrorGrader.setup(list, highScore, lowScore);
            this.runRight = RunRightGrader.setupNoPass(list, highScore, lowScore);
            this.runError = RunErrorGrader.setup(list, highScore, lowScore);
        }
    }
}
