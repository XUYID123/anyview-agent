package com.anyview.exercise.service.score;

import com.anyview.entity.Exercise;
import com.anyview.exercise.entity.ExerciseScoringCriteria;
import com.anyview.exercise.service.score.grader.ProcessGrader2;
import com.anyview.exercise.service.score.grader.QualityGrader2;
import com.anyview.exercise.util.ExerciseHelper;

import java.util.*;
import java.util.stream.Collectors;

public class ExerciseGrader2 {

    private ProcessGrader2 processPassGrader;

    private ProcessGrader2 processNoPassGrader;

    private QualityGrader2 qualityPassGrader;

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

    private List<ExerciseScoringCriteria> pass;

    private List<ExerciseScoringCriteria> noPass;

    public static ExerciseGrader2 setup(List<ExerciseScoringCriteria> base){
        List<ExerciseScoringCriteria> pass = base.stream()
                .filter(e -> e.getExerciseStatus() == PAST)
                .collect(Collectors.toList());
        List<ExerciseScoringCriteria> noPass = base.stream()
                .filter(e -> e.getExerciseStatus() != PAST)
                .collect(Collectors.toList());
        ExerciseGrader2 exerciseGrader = new ExerciseGrader2();
        exerciseGrader.pass = pass;
        exerciseGrader.noPass = noPass;
        exerciseGrader.processPassGrader = ProcessGrader2
                .setUpPass(pass, exerciseGrader.highScore, exerciseGrader.passLowScore);
        exerciseGrader.processNoPassGrader = ProcessGrader2
                .setUpUnPass(noPass, exerciseGrader.passLowScore - 1, exerciseGrader.lowScore);
        exerciseGrader.qualityPassGrader = QualityGrader2.setupPass(pass,exerciseGrader.highScore, exerciseGrader.passLowScore);
        return exerciseGrader;
    }

    public ExerciseGrader2 setProcessProportion(int proportion) {
        if (proportion >= 0 && proportion <= 100) {
            this.processProportion = proportion;
        }
        return this;
    }

    public List<ExerciseScoringCriteria> score(List<Exercise> list) {
        List<ExerciseScoringCriteria> needUpdate = new LinkedList<>();
        HashMap<Long,Exercise> eidMap = new HashMap<>();
        HashSet<Long> eidSet = new HashSet<>();
        list.forEach(exercise -> {
            eidMap.put(exercise.getEid(), exercise);
            eidSet.add(exercise.getEid());
        });

        Map<Long, Float> qualityScore = qualityPassGrader.score(eidSet);
        float process, quality;
        for (ExerciseScoringCriteria esc :
                pass) {
            process = ExerciseHelper.parseIfNull(esc.getProcessScore(), 0f);
            quality = ExerciseHelper.parseIfNull(esc.getQualityScore(), 0f);
            if (eidSet.contains(esc.getEid())){
                if (isManualAuto(esc.getManualProcessScore())){
                    process = processPassGrader.scorePass(esc);
                }
                if (isManualAuto(esc.getManualQualityScore())) {
                    quality = qualityScore.get(esc.getEid());
                }
                float score = (process * processProportion + quality * (100 - processProportion)) / 100;
                if (isNeedUpdateAndSet(process, quality, score, eidMap.get(esc.getEid()))) {
                    esc.setProcessScore(process);
                    esc.setQualityScore(quality);
                    esc.setScore(score);
                    needUpdate.add(esc);
                }
            }
        }
        for (ExerciseScoringCriteria esc :
                noPass) {
            process = ExerciseHelper.parseIfNull(esc.getProcessScore(), 0f);
            quality = ExerciseHelper.parseIfNull(esc.getQualityScore(), 0f);
            if (eidSet.contains(esc.getEid())){
                if (isManualAuto(esc.getManualProcessScore())){
                    process = processPassGrader.scoreUnPass(esc);
                }
                if (isManualAuto(esc.getManualQualityScore())) {
                    quality = 0;
                }
                float score = (process * processProportion + quality * (100 - processProportion)) / 100;
                if (isNeedUpdateAndSet(process, quality, score, eidMap.get(esc.getEid()))) {
                    esc.setProcessScore(process);
                    esc.setQualityScore(quality);
                    esc.setScore(score);
                    needUpdate.add(esc);
                }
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
