package com.anyview.exercise.entity;

import com.anyview.entity.Exercise;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExerciseScoringCriteria {

    /**
        作业答案ID
     */
    private Long eid;

    /**
     * 题目ID
     */
    private Long pid;


    /**
     * 运行错误次数
     **/
    private Integer runErrCount = 0;

    /**
     * 编译次数
     **/
    private Integer cmpCount = 0;

    /**
     * 编译正确次数
     **/
    private Integer cmpRightCount = 0;

    /**
     * 编译错误次数
     **/
    private Integer cmpErrorCount = 0;

    /**
     * 运行正确次数
     **/
    private Integer runRightCount = 0;


    /**
     * 完成情况
     */
    private Integer exerciseStatus;


    /**
     * 完成题目所花时间（秒）
     */
    private Long accumTime = 0L;

    /**
     * 综合分
     */
    private Float score = 0f;

    /**
     * 质量分
     */
    private Float qualityScore = 0f;

    /**
     * 过程分
     */
    private Float processScore = 0f;


    /**
     * 质量分自动评分：0/null自动，1手动
     */
    private Integer manualQualityScore;

    /** 过程分自动评分：0/null自动，1手动 **/
    private Integer manualProcessScore;


    /**
     * 圈复杂度
     */
    private double cyclomaticComplexity;

    /**
     * 数据结构复杂度
     */
    private double dataStructureComplexity;

    /**
     * 扇入扇出复杂度
     */
    private double faninFanoutComplexity;

    /**
     * 程序长度复杂度
     */
    private double halsteadComplexity;

    /**
     * 嵌套复杂度
     */
    private double nestedComplexity;

    /**
     * 时间复杂度
     */
    private double timeComplexity;

    /**
     * 空间复杂度
     */
    private double spaceComplexity;


    public static List<ExerciseScoringCriteria> buildExerciseScoringCriteria(List<Exercise> proExeList, List<ExerciseComplexity> exerciseComplexities) {
        if (CollectionUtils.isEmpty(exerciseComplexities)){
            return proExeList.stream().map(e -> new ExerciseScoringCriteria(e.getEid(), e.getPid(), e.getRunErrCount(), e.getCmpCount(), e.getCmpRightCount(), e.getCmpErrorCount(),
                    e.getRunRightCount(), e.getExerciseStatus(), e.getAccumTime(), e.getScore(), e.getQualityScore(), e.getProcessScore(),
                    e.getManualQualityScore(), e.getManualProcessScore(), 0, 0,
                    0, 0, 0,
                    0, 0)).collect(Collectors.toList());
        }
        Map<Long, List<ExerciseComplexity>> collect = exerciseComplexities.stream().collect(Collectors.groupingBy(ExerciseComplexity::getPid));
        return proExeList.stream().map(e -> {
            ExerciseComplexity exerciseComplexity = collect.get(e.getPid()).get(0);
            return new ExerciseScoringCriteria(e.getEid(), e.getPid(), e.getRunErrCount(), e.getCmpCount(), e.getCmpRightCount(), e.getCmpErrorCount(),
                    e.getRunRightCount(), e.getExerciseStatus(), e.getAccumTime(), e.getScore(), e.getQualityScore(), e.getProcessScore(),
                    e.getManualQualityScore(), e.getManualProcessScore(), exerciseComplexity.getCyclomaticComplexity(), exerciseComplexity.getDataStructureComplexity(),
                    exerciseComplexity.getFaninFanoutComplexity(), exerciseComplexity.getHalsteadComplexity(), exerciseComplexity.getNestedComplexity(),
                    exerciseComplexity.getTimeComplexity(), exerciseComplexity.getSpaceComplexity());
        }).collect(Collectors.toList());
    }
}
