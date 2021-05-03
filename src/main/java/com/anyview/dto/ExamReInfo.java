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
    private Long vId;
    //班级id
    private Long classId;
    private Long nowExerciseId;
    private Long nextExerciseId;
}
