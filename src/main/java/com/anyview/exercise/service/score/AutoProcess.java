package com.anyview.exercise.service.score;

import com.anyview.entity.Exercise;
import com.anyview.exercise.util.ExerciseHelper;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 质量分自动评分
 * 目标：某作业表某班全班做题数据
 * @author xql
 */
@NoArgsConstructor
public class AutoProcess {

    public static final int PARAM_AUTO = 0;

    public static final int PARAM_AUTO_MANUAL = 1;

    public static final int PARAM_ALL = 2;

    private static final int PAST = 2;

    /** 通过 */

    private int crMaxPast;

    private int crMinPast;

    private int ceMaxPast;

    private int ceMinPast;

    private int rrMaxPast;

    private int rrMinPast;

    private int reMaxPast;

    private int reMinPast;

    private int atMaxPast;

    private int atMinPast;

    /** 未通过 */

    private int crMaxNoPass;

    private int ceMaxNoPass;

    private int rrMaxNoPass;

    private int reMaxNoPass;

    public static AutoProcess newInstance() {
        return new AutoProcess();
    }

    public AutoProcess setBase(List<Exercise> base) {
        return setBase(base, PARAM_AUTO);
    }

    public AutoProcess setBase(List<Exercise> base, int param) {
        initBase(base, param);
        return this;
    }

    private void initBase(List<Exercise> base, int param) {
        List<Exercise> pastBase = base.stream().filter(e -> ExerciseHelper.parseIfNull(e.getManualProcessScore(),0) <= param && e.getExerciseStatus() == PAST).collect(Collectors.toList());
        List<Exercise> noPassBase = base.stream().filter(e -> ExerciseHelper.parseIfNull(e.getManualProcessScore(),0) <= param && e.getExerciseStatus() != PAST).collect(Collectors.toList());
        initPast(pastBase);
        initNoPass(noPassBase);
    }

    private void initPast(List<Exercise> past) {
        this.crMaxPast = past.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpRightCount(),0)).max().orElse(0);
    }

    private void initNoPass(List<Exercise> noPass) {

    }

}
