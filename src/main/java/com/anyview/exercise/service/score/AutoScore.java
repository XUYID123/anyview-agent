package com.anyview.exercise.service.score;

import com.anyview.entity.Exercise;
import com.anyview.exercise.util.ExerciseHelper;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <h>自动评分服务类</h>
 * <p>！！！仅自动计算单道题目的做题数据，多题目请分开处理</p>
 * <p>对于数据的修改都在原对象上，即会在被传入的做题数据列表上进行修改</p>
 * <p>
 *     TODO: 过程分自动评分的最大最小值的获取，是依据传入的需要评分的做题数据得出，可能需要分开来
 * </p>
 * <p>
 *     TODO: 可能需要拆成两个类（质量分自动评分类、过程分自动评分类）
 * </p>
 * @author xql
 */
@Slf4j
public class AutoScore {

    /**
     * 单道题目的做题数据
     */
    private final List<Exercise> exercises;

    /**
     * 需要更新到数据库的对象
     */
    private final Map<Long, Exercise> needUpdates;

    /**
     * 通过可自动评分过程分最高分
     */
    private float pastProcessHighestScore = 100;

    /**
     * 通过可自动评分过程分最低分
     */
    private float pastProcessLowestScore = 50;

    /**
     * 未通过可自动评分过程分最高分
     */
    private float noPassProcessHighestScore = 49;

    /**
     * 未通过可自动评分过程分最低分
     */
    private float noPassProcessLowestScore = 0;

    /**
     * 通过的
     * 并且
     * 可自动评过程分的做题数据
     */
    private List<Exercise> pastProcess;

    /**
     * 未通过的
     * 并且
     * 可自动评过程分的做题数据
     */
    private List<Exercise> noPassProcess;

    /**
     * 通过的
     * 并且
     * 可自动评质量分的做题数据
     */
    private List<Exercise> pastQuality;

    /**
     * 未通过的
     * 并且
     * 可自动评质量分的做题数据
     */
    private List<Exercise> noPassQuality;

    /**
     * 过程分所占比例
     */
    private int proportion = 30;

    /**
     * 判断需要更新的精度
     * 防止全更新
     */
    private double accuracy = 0.1;

    /**
     * 通过标志
     */
    private static final int PAST = 2;


    /**
     * 填充数据，构造对象
     * @param exercises 单个题目的做题数据
     * @return AutoScore对象
     */
    public static AutoScore fill(List<Exercise> exercises) {
        if (exercises == null || exercises.size() <= 0) {
            throw new RuntimeException("数据为空");
        }
        AutoScore autoScore = new AutoScore(exercises);
        autoScore.init();
        return autoScore;
    }

    /**
     * 初始化
     */
    private void init() {
        this.pastProcess = this.exercises
                .stream()
                .filter(e -> e.getExerciseStatus() == PAST && ExerciseHelper.parseIfNull(e.getManualProcessScore(),0) == 0)
                .collect(Collectors.toList());
        this.noPassProcess = this.exercises
                .stream()
                .filter(e -> e.getExerciseStatus() != PAST && ExerciseHelper.parseIfNull(e.getManualProcessScore(),0) == 0)
                .collect(Collectors.toList());
        this.pastQuality = this.exercises
                .stream()
                .filter(e -> e.getExerciseStatus() == PAST && ExerciseHelper.parseIfNull(e.getManualQualityScore(),0) == 0)
                .collect(Collectors.toList());
        this.noPassQuality = this.exercises
                .stream()
                .filter(e -> e.getExerciseStatus() != PAST && ExerciseHelper.parseIfNull(e.getManualQualityScore(),0) == 0)
                .collect(Collectors.toList());
    }

    /**
     * 设可自动评过程分的最高和最低分
     * 设置条件：参数非空
     * @param pastProcessHighestScore 通过的最高过程分
     * @param pastProcessLowestScore 通过的最低过程分
     * @param noPassProcessHighestScore 未通过的最高过程分
     * @param noPassProcessLowestScore 未通过的最低过程分
     * @return 对象本身
     */
    public AutoScore setProcessHighestOrLowestScore(Float pastProcessHighestScore, Float pastProcessLowestScore, Float noPassProcessHighestScore, Float noPassProcessLowestScore) {
        if (pastProcessHighestScore != null) {
            this.pastProcessHighestScore = pastProcessHighestScore;
        }
        if (pastProcessLowestScore != null) {
            this.pastProcessLowestScore = pastProcessLowestScore;
        }
        if (noPassProcessHighestScore != null) {
            this.noPassProcessHighestScore = noPassProcessHighestScore;
        }
        if (noPassProcessLowestScore != null) {
            this.noPassProcessLowestScore = noPassProcessLowestScore;
        }
        return this;
    }

    /**
     * 自动评分
     * 包括质量分、过程分、综合分
     * 注意：先设置过程分比例
     * @return 对象本身
     */
    public AutoScore auto() {
        autoQuality();
        autoProcess();
        autoScore();
        return this;
    }

    /**
     * 自动评过程分
     * @return 对象本身
     */
    public AutoScore autoProcess() {
        autoPastProcess();
        autoNoPassProcess();
        return this;
    }

    /**
     * 自动评质量分
     * @return 对象本身
     */
    public AutoScore autoQuality() {
        autoPastQuality();
        autoNoPassQuality();
        return this;
    }

    /**
     * 自动评综合分
     * @return 对象本身
     */
    public AutoScore autoScore() {
        List<Exercise> exerciseList = exercises
                .stream()
                .filter(e -> ExerciseHelper.parseIfNull(e.getManualProcessScore(), 0) != 2
                        && ExerciseHelper.parseIfNull(e.getManualQualityScore(), 0) != 2)
                .collect(Collectors.toList());
        for (Exercise exercise : exerciseList) {
            float score = (ExerciseHelper.parseIfNull(exercise.getProcessScore(), 0f) * proportion + ExerciseHelper.parseIfNull(exercise.getQualityScore(), 0f) * (100 - proportion)) / 100;
            if (exercise.getScore() == null || Math.abs(exercise.getScore() - score) >= accuracy) {
                needUpdates.putIfAbsent(exercise.getEid(), exercise);
            }
            exercise.setScore(score);
        }
        return this;
    }

    /**
     * 获取需要更新的对象列表
     * @return 需要更新的对象列表
     */
    public List<Exercise> getNeedUpdateList() {
        return new LinkedList<>(needUpdates.values());
    }

    /**
     * 设置过程分比例
     * @param proportion 过程分比例[0,100]，默认30
     * @return 对象本身
     */
    public AutoScore setProcessProportion(int proportion) {
        this.proportion = proportion;
        return this;
    }

    /**
     * 设置相等判断精度
     * @param accuracy 精度 > 0
     * @return 对象本身
     */
    public AutoScore setUpdateAccuracy(double accuracy) {
        if (accuracy >= 0) {
            this.accuracy = accuracy;
        }
        return this;
    }

    /**
     * 自动评通过的过程分
     * TODO 完善
     */
    public void autoPastProcess() {
        if (pastProcess.size() <= 0) {
            return;
        }
        // 最大编译正确
        int crMax = pastProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpRightCount(),0)).max().orElse(0);
        // 最小编译正确
        int crMin = pastProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpRightCount(),0)).min().orElse(0);
        // 最大编译错误
        int ceMax = pastProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpErrorCount(),0)).max().orElse(0);
        // 最小编译错误
        int ceMin = pastProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpErrorCount(),0)).min().orElse(0);
        // 最大运行正确
        int rrMax = pastProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunRightCount(),0)).max().orElse(0);
        // 最小运行正确
        int rrMin = pastProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunRightCount(),0)).min().orElse(0);
        // 最小运行错误
        int reMin = pastProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunErrCount(),0)).min().orElse(0);
        // 最大运行错误
        int reMax = pastProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunErrCount(),0)).max().orElse(0);
        // 最大时长
        long atMax = pastProcess.stream().mapToLong(e -> ExerciseHelper.parseIfNull(e.getAccumTime(),0L)).max().orElse(0);
        // 最小时长
        long atMin = pastProcess.stream().mapToLong(e -> ExerciseHelper.parseIfNull(e.getAccumTime(),0L)).min().orElse(0);

        log.info("autoPastProcess: crmax({}), crmin({}), cemax({}), cemin({}), rrmax({}), rrmin({}), remax({}), remin({}), atmax({}), atmin({})",
                crMax, crMin, ceMax, ceMin, rrMax, rrMin, reMax, reMin, atMax, atMin);

        for (Exercise exercise : pastProcess) {
            float processScore = 0f;
            // 累加求平均值
            processScore += exercise.getCmpRightCount() == null
                    // 未编译正确
                    ? pastProcessLowestScore
                    : moreSmallMoreHighAlgorithm(crMax, crMin, exercise.getCmpRightCount(), pastProcessHighestScore, pastProcessLowestScore);

            processScore += exercise.getCmpErrorCount() == null
                    ? pastProcessHighestScore
                    : moreSmallMoreHighAlgorithm(ceMax, ceMin, exercise.getCmpErrorCount(), pastProcessHighestScore, pastProcessLowestScore);

            processScore += exercise.getRunRightCount() == null
                    // 未运行正确
                    ? pastProcessLowestScore
                    : moreSmallMoreHighAlgorithm(rrMax, rrMin, exercise.getRunRightCount(), pastProcessHighestScore, pastProcessLowestScore);

            processScore += exercise.getRunErrCount() == null
                    ? pastProcessHighestScore
                    : moreSmallMoreHighAlgorithm(reMax, reMin, exercise.getRunErrCount(), pastProcessHighestScore, pastProcessLowestScore);

            processScore += exercise.getAccumTime() == null
                    ? pastProcessHighestScore
                    : moreSmallMoreHighAlgorithm(atMax, atMin, exercise.getAccumTime(), pastProcessHighestScore, pastProcessLowestScore);

            processScore /= 5;
            if (exercise.getProcessScore() == null || Math.abs(processScore - exercise.getProcessScore()) >= accuracy) {
                // 放入更新集合
                needUpdates.putIfAbsent(exercise.getEid(), exercise);
            }
            exercise.setProcessScore(processScore);
        }
    }

    /**
     * 自动评未通过的过程分
     * TODO 完善
     */
    public void autoNoPassProcess() {
        if (noPassProcess.size() <= 0) {
            return;
        }
        // 最大编译正确
        int crMax = noPassProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpRightCount(),0)).max().orElse(0);
        // 最小编译正确
        int crMin = noPassProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpRightCount(),0)).min().orElse(0);
        // 最大编译错误
        int ceMax = noPassProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpErrorCount(),0)).max().orElse(0);
        // 最小编译错误
        int ceMin = noPassProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpErrorCount(),0)).min().orElse(0);
        // 最大运行正确
        int rrMax = noPassProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunRightCount(),0)).max().orElse(0);
        // 最小运行正确
        int rrMin = noPassProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunRightCount(),0)).min().orElse(0);
        // 最小运行错误
        int reMin = noPassProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunErrCount(),0)).min().orElse(0);
        // 最大运行错误
        int reMax = noPassProcess.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunErrCount(),0)).max().orElse(0);

        log.info("autoNoPassProcess: crmax({}), crmin({}), cemax({}), cemin({}), rrmax{}, rrmin{}, remax({}), remin({})",
                crMax, crMin, ceMax, ceMin, rrMax, rrMin, reMax, reMin);

        for (Exercise exercise : noPassProcess) {
            float processScore = 0f;
            // 累加求平均值。null则取最高分，因为通过了题目（可能需要改动数据库设置其默认值）
            processScore += exercise.getCmpRightCount() == null
                    ? noPassProcessLowestScore
                    : moreBigMoreHighAlgorithm(crMax, crMin, exercise.getCmpRightCount(), noPassProcessHighestScore, noPassProcessLowestScore);

            processScore += exercise.getCmpErrorCount() == null
                    ? noPassProcessHighestScore
                    : moreSmallMoreHighAlgorithm(ceMax, ceMin, exercise.getCmpErrorCount(), noPassProcessHighestScore, noPassProcessLowestScore);

            processScore += exercise.getRunRightCount() == null
                    ? noPassProcessLowestScore
                    : moreBigMoreHighAlgorithm(crMax, crMin, exercise.getRunRightCount(), noPassProcessHighestScore, noPassProcessLowestScore);

            processScore += exercise.getRunErrCount() == null
                    ? noPassProcessHighestScore
                    : moreSmallMoreHighAlgorithm(reMax, reMin, exercise.getRunErrCount(), noPassProcessHighestScore, noPassProcessLowestScore);

            processScore /= 4;
            // 更新条件
            if (exercise.getProcessScore() == null || Math.abs(processScore - exercise.getProcessScore()) >= accuracy) {
                // 放入更新集合
                needUpdates.putIfAbsent(exercise.getEid(), exercise);
            }
            exercise.setProcessScore(processScore);
        }
    }

    /**
     * 自动评通过的质量分
     * TODO 完善
     */
    public void autoPastQuality() {
        // TODO
        // softwareComplexityAlgorithm(null);
        // timeComplexityAlgorithm(null);
        // spatialComplexityAlgorithm(null);

        // 临时使用
        if (pastQuality.size() <= 0) {
            return;
        }
        // 最大编译正确
        int crMax = pastQuality.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpRightCount(),0)).max().orElse(0);
        // 最小编译正确
        int crMin = pastQuality.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpRightCount(),0)).min().orElse(0);
        // 最大编译错误
        int ceMax = pastQuality.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpErrorCount(),0)).max().orElse(0);
        // 最小编译错误
        int ceMin = pastQuality.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getCmpErrorCount(),0)).min().orElse(0);
        // 最大运行正确
        int rrMax = pastQuality.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunRightCount(),0)).max().orElse(0);
        // 最小运行正确
        int rrMin = pastQuality.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunRightCount(),0)).min().orElse(0);
        // 最小运行错误
        int reMin = pastQuality.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunErrCount(),0)).min().orElse(0);
        // 最大运行错误
        int reMax = pastQuality.stream().mapToInt(e -> ExerciseHelper.parseIfNull(e.getRunErrCount(),0)).max().orElse(0);
        // 最大时长
        long atMax = pastQuality.stream().mapToLong(e -> ExerciseHelper.parseIfNull(e.getAccumTime(),0L)).max().orElse(0);
        // 最小时长
        long atMin = pastQuality.stream().mapToLong(e -> ExerciseHelper.parseIfNull(e.getAccumTime(),0L)).min().orElse(0);

        log.info("autoPastProcess: crmax({}), crmin({}), cemax({}), cemin({}), rrmax({}), rrmin({}), remax({}), remin({}), atmax({}), atmin({})",
                crMax, crMin, ceMax, ceMin, rrMax, rrMin, reMax, reMin, atMax, atMin);

        for (Exercise exercise : pastQuality) {
            float qualityScore = 0f;
            // 累加求加权平均值
            qualityScore += (exercise.getCmpRightCount() == null
                    // 未编译正确
                    ? pastProcessLowestScore
                    : moreSmallMoreHighAlgorithm(crMax, crMin, exercise.getCmpRightCount(), pastProcessHighestScore, pastProcessLowestScore)) * 3;

            qualityScore += exercise.getCmpErrorCount() == null
                    ? pastProcessHighestScore
                    : moreSmallMoreHighAlgorithm(ceMax, ceMin, exercise.getCmpErrorCount(), pastProcessHighestScore, pastProcessLowestScore);

            qualityScore += (exercise.getRunRightCount() == null
                    // 未运行正确
                    ? pastProcessLowestScore
                    : moreSmallMoreHighAlgorithm(rrMax, rrMin, exercise.getRunRightCount(), pastProcessHighestScore, pastProcessLowestScore)) * 3;

            qualityScore += exercise.getRunErrCount() == null
                    ? pastProcessHighestScore
                    : moreSmallMoreHighAlgorithm(reMax, reMin, exercise.getRunErrCount(), pastProcessHighestScore, pastProcessLowestScore);

            qualityScore += (exercise.getAccumTime() == null
                    ? pastProcessHighestScore
                    : moreSmallMoreHighAlgorithm(atMax, atMin, exercise.getAccumTime(), pastProcessHighestScore, pastProcessLowestScore)) * 3;

            qualityScore /= 11;
            if (exercise.getQualityScore() == null || Math.abs(qualityScore - exercise.getQualityScore()) >= accuracy) {
                // 放入更新集合
                needUpdates.putIfAbsent(exercise.getEid(), exercise);
            }
            exercise.setQualityScore(qualityScore);
        }
    }

    /**
     * 自动评未通过的质量分
     * TODO 完善。目前未通过都为0
     */
    public void autoNoPassQuality() {
        for (Exercise exercise : noPassQuality) {
            exercise.setQualityScore(0f);
            if (exercise.getQualityScore() == null || exercise.getQualityScore() != 0f) {
                needUpdates.putIfAbsent(exercise.getEid(), exercise);
            }
        }
    }


    /**
     * 通过的过程分自动评分算法：
     * 区间 [minValue,value] 在 [minValue,maxValue] 所占比例越小，分数越高
     * @param maxValue 最大值
     * @param minValue 最小值
     * @param value 需计算的值
     * @return 分数[0,100]
     */
    private Float moreSmallMoreHighAlgorithm(long maxValue, long minValue, long value, float highestScore, float lowestScore) {
        // 相等，应该还未做题，或者少数人做了，都最低分
        if (maxValue == minValue) {
            return lowestScore;
        }
        // value越小，分越高
        return (highestScore - lowestScore) * (maxValue - value) / (maxValue - minValue) + lowestScore;
    }

    /**
     * 未通过的过程分自动评分算法：
     * 区间 [minValue,value] 在 [minValue,maxValue] 所占比例越大，分数越高
     * @param maxValue 最大值
     * @param minValue 最小值
     * @param value 需计算的值
     * @return 分数[0,100]
     */
    private Float moreBigMoreHighAlgorithm(long maxValue, long minValue, long value, float highestScore, float lowestScore) {
        // 相等，应该还未做题，或者少数人做了，都最低分
        if (maxValue == minValue) {
            return lowestScore;
        }
        // value越大，分越高
        return (highestScore - lowestScore) * (value - minValue) / (maxValue - minValue) + lowestScore;
    }

    /**
     * 代码可读性
     * TODO
     * @param code 代码
     * @return 分数[0,100]
     */
    private Float readabilityAlgorithm(String code) {
        return 0f;
    }

    /**
     * 软件复杂度算法
     * TODO
     * @param code 代码
     * @return 分数[0,100]
     */
    private Float softwareComplexityAlgorithm(String code) {
        // TODO 程序长度复杂度、圈复杂度、嵌套复杂度、扇入（待定）/扇出复杂度、数据流复杂度、数据结构复杂度、面向对象复杂度（待定）
        return 0f;
    }

    /**
     * 时间复杂度算法
     * TODO
     * @param code 代码
     * @return 分数[0,100]
     */
    private Float timeComplexityAlgorithm(String code) {
        return 0f;
    }

    /**
     * 空间复杂度算法
     * TODO
     * @param code 代码
     * @return 分数[0,100]
     */
    private Float spatialComplexityAlgorithm(String code) {
        return 0f;
    }


    private AutoScore(List<Exercise> exercises) {
        this(exercises, new HashMap<>());
    }

    private AutoScore(List<Exercise> exercises, Map<Long, Exercise> needUpdates) {
        this.exercises = exercises;
        this.needUpdates = needUpdates;
    }
}