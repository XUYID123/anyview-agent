package com.anyview.exercise.bo;

import lombok.Data;

/**
 * 接收exercise评分
 */
@Data
public class ExerciseScoreUpdateBo {

    private Long eid;

    private Float score;

    private Integer type;

}
