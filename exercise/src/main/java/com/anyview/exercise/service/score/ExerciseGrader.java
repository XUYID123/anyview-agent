package com.anyview.exercise.service.score;

import com.anyview.entity.Exercise;
import com.anyview.exercise.service.score.grader.ProcessGrader;
import com.anyview.exercise.service.score.grader.QualityGrader;
import com.anyview.exercise.util.ExerciseHelper;

import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <h>Exercise评分器</h>
 * <p>！！！仅对单道题目的做题进行评分，多题目的需要构造多个此评分器多次处理</p>
 * <p>对于评分的结果会直接修改在原对象上，即在score方法传入的list里的对象上</p>
 * @author xql
 */
public class ExerciseGrader {

    /*
    4个评分器
     */

    private ProcessGrader processPassGrader;

    private ProcessGrader processNoPassGrader;

    private QualityGrader qualityPassGrader;

    private QualityGrader qualityNoPassGrader;

    /*
    以下几个属性可以设置方法传入，不过一般固定，需要再加
     */

    /**
     * 过程分最高分
     */
    private float highScore = 100;

    /**
     * 题目通过时，过程分最低分：此分
     * 未通过时，过程分最高分：此分-1
     */
    private float passLowScore = 50;

    /**
     * 过程分最低分
     */
    private float lowScore = 0;

    /**
     * 过程分所占比例
     */
    private int processProportion = 30;

    /**
     * 通过标志
     */
    private static final int PAST = 2;

    /**
     * 判断需要更新的精度
     * 防止全更新
     */
    private double accuracy = 0.1;

    /**
     * 构造
     * @param base 用来统计的基本数据集，被统计后提供评分依据
     * @return 评分器
     */
    public static ExerciseGrader setup(List<Exercise> base) {
        List<Exercise> pass = base.stream()
                .filter(e -> e.getExerciseStatus() == PAST)
                .collect(Collectors.toList());
        List<Exercise> noPass = base.stream()
                .filter(e -> e.getExerciseStatus() != PAST)
                .collect(Collectors.toList());
        ExerciseGrader exerciseGrader = new ExerciseGrader();
        exerciseGrader.processPassGrader = ProcessGrader
                .setupPass(pass, exerciseGrader.highScore, exerciseGrader.passLowScore);
        exerciseGrader.processNoPassGrader = ProcessGrader
                .setupNoPass(noPass, exerciseGrader.passLowScore - 1, exerciseGrader.lowScore);
        exerciseGrader.qualityPassGrader = QualityGrader.setupPass();
        exerciseGrader.qualityNoPassGrader = QualityGrader.setupNoPass();
        return exerciseGrader;
    }

    /**
     * 评分
     * @param list 被评分的对象集
     * @return 评分后需要更新的对象集
     */
    public List<Exercise> score(List<Exercise> list) {
        List<Exercise> pass = list.stream()
                .filter(e -> e.getExerciseStatus() == PAST)
                .collect(Collectors.toList());
        List<Exercise> noPass = list.stream()
                .filter(e -> e.getExerciseStatus() != PAST)
                .collect(Collectors.toList());
        List<Exercise> needUpdate = new LinkedList<>();
        needUpdate.addAll(scorePass(pass));
        needUpdate.addAll(scoreNoPass(noPass));
        return needUpdate;
    }

    public ExerciseGrader setProcessProportion(int proportion) {
        if (proportion >= 0 && proportion <= 100) {
            this.processProportion = proportion;
        }
        return this;
    }

    private List<Exercise> scorePass(List<Exercise> list) {
        // 质量分暂时使用过程分的评分标准
        List<Exercise> needUpdate = new LinkedList<>();
        float process, quality;

        for (Exercise exercise : list) {
            process = ExerciseHelper.parseIfNull(exercise.getProcessScore(), 0f);
            quality = ExerciseHelper.parseIfNull(exercise.getQualityScore(), 0f);
            // 能否评分
            if (isManualAuto(exercise.getManualProcessScore())) {
                process = processPassGrader.score(exercise);
            }
            if (isManualAuto(exercise.getManualQualityScore())) {
                // TODO: float quality = qualityPassGrader.score(exercise);
                quality = process;
            }
            // 总分
            float score = (process * processProportion + quality * (100 - processProportion)) / 100;
            if (isNeedUpdateAndSet(process, quality, score, exercise)) {
                needUpdate.add(exercise);
            }
        }
        return needUpdate;
    }

    private List<Exercise> scoreNoPass(List<Exercise> list) {
        List<Exercise> needUpdate = new LinkedList<>();
        float process, quality;

        for (Exercise exercise : list) {
            process = ExerciseHelper.parseIfNull(exercise.getProcessScore(), 0f);
            quality = ExerciseHelper.parseIfNull(exercise.getQualityScore(), 0f);
            // 能否评分
            if (isManualAuto(exercise.getManualProcessScore())) {
                process = processNoPassGrader.score(exercise);
            }
            if (isManualAuto(exercise.getManualQualityScore())) {
                quality = qualityNoPassGrader.score(exercise);
            }
            // 总分
            float score = (process * processProportion + quality * (100 - processProportion)) / 100;
            if (isNeedUpdateAndSet(process, quality, score, exercise)) {
                needUpdate.add(exercise);
            }
        }
        return needUpdate;
    }

    private boolean isNeedUpdateAndSet(float process, float quality, float score, Exercise exercise) {
        float oldProcess = ExerciseHelper.parseIfNull(exercise.getProcessScore(), 0f);
        float oldQuality = ExerciseHelper.parseIfNull(exercise.getQualityScore(), 0f);
        float oldScore = ExerciseHelper.parseIfNull(exercise.getScore(), 0f);
        boolean need = false;
        if (Math.abs(process - oldProcess) >= accuracy) {
            exercise.setProcessScore(process);
            need = true;
        }
        if (Math.abs(quality - oldQuality) >= accuracy) {
            exercise.setQualityScore(quality);
            need = true;
        }
        if (Math.abs(score - oldScore) >= accuracy) {
            exercise.setScore(score);
            need = true;
        }
        return need;
    }

    private boolean isManualAuto(Integer manual) {
        return manual == null || manual == 0;
    }
}
