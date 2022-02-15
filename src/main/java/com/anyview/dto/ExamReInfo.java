package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author CZM
 * @create 2020/11/4
 * 测websocket请求实体类
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class ExamReInfo {

    /** 作业表id */
    private Long vId;

    /** 班级id */
    private Long classId;

    /** 当前答案id */
    private Long nowExerciseId;

    /** 下一个答案id */
    private Long nextExerciseId;

    /** 是否是自动提交 0-否 1-是 **/
    private Integer isAutoSubmit;

    public ExamReInfo(Long vId, Long classId, Long nowExerciseId) {
        this.vId = vId;
        this.classId = classId;
        this.nowExerciseId = nowExerciseId;
    }
}
