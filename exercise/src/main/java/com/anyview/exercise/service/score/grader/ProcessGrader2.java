package com.anyview.exercise.service.score.grader;

import com.anyview.exercise.entity.ExerciseScoringCriteria;
import com.anyview.exercise.service.score.grader.factorgrader.*;

import java.util.List;

/**
 * 过程分自动评分
 */
public  class ProcessGrader2 {

    private float highScore;

    private float lowScore;

    private ComRightGrader2 comRight;

    private ComErrorGrader2 comError;

    private RunRightGrader2 runRight;

    private RunErrorGrader2 runError;

    private AccumTimeGrader2 accumTime;

    private List<ExerciseScoringCriteria> list;


    public static ProcessGrader2 setUpPass(List<ExerciseScoringCriteria> list, float highScore, float lowScore) {
        ProcessGrader2 processGrader2 = new ProcessGrader2();
        processGrader2.list = list;
        processGrader2.highScore = highScore;
        processGrader2.lowScore = lowScore;
        processGrader2.comRight = new ComRightGrader2(highScore, lowScore);
        processGrader2.comError = new ComErrorGrader2(highScore, lowScore);
        processGrader2.runRight = new RunRightGrader2(highScore, lowScore);
        processGrader2.runError = new RunErrorGrader2(highScore, lowScore);
        processGrader2.accumTime = new AccumTimeGrader2(highScore, lowScore);
        for (ExerciseScoringCriteria esc:
             list) {
            processGrader2.comRight.compare(esc.getCmpRightCount());
            processGrader2.comError.compare(esc.getCmpErrorCount());
            processGrader2.runRight.compare(esc.getRunRightCount());
            processGrader2.runError.compare(esc.getRunErrCount());
            processGrader2.accumTime.compare(esc.getAccumTime());
        }
        return processGrader2;
    }

    public static ProcessGrader2 setUpUnPass(List<ExerciseScoringCriteria> list, float highScore, float lowScore) {
        ProcessGrader2 processGrader2 = new ProcessGrader2();
        processGrader2.list = list;
        processGrader2.highScore = highScore;
        processGrader2.lowScore = lowScore;
        processGrader2.comRight = new ComRightGrader2(highScore, lowScore);
        processGrader2.comError = new ComErrorGrader2(highScore, lowScore);
        processGrader2.runRight = new RunRightGrader2(highScore, lowScore);
        processGrader2.runError = new RunErrorGrader2(highScore, lowScore);
        for (ExerciseScoringCriteria esc:
                list) {
            processGrader2.comRight.compare(esc.getCmpRightCount());
            processGrader2.comError.compare(esc.getCmpErrorCount());
            processGrader2.runRight.compare(esc.getRunRightCount());
            processGrader2.runError.compare(esc.getRunErrCount());
        }
        return processGrader2;
    }
    
    public float scorePass(ExerciseScoringCriteria exercise) {
        // 对每个因子评分
        float cr = comRight.scorePass(exercise.getCmpRightCount());
        float ce = comError.score(exercise.getCmpErrorCount());
        float rr = runRight.scorePass(exercise.getRunRightCount());
        float re = runError.score(exercise.getRunErrCount());
        float at = accumTime.score(exercise.getAccumTime());
        // 平均值
        return (cr + ce + rr + re + at) / 5;
    }


    public float scoreUnPass(ExerciseScoringCriteria exercise) {
        // 对每个因子评分
        float cr = comRight.scoreUnPass(exercise.getCmpRightCount());
        float ce = comError.score(exercise.getCmpErrorCount());
        float rr = runRight.scoreUnPass(exercise.getRunRightCount());
        float re = runError.score(exercise.getRunErrCount());
        // 平均值
        return (cr + ce + rr + re) / 4;
    }

  
}
