package com.anyview.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 在线批量检测信息dto
 * @Author hwy
 * @Date 2021/5/24
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionBatchDetailDto {

    /** 检测批号 */
    private String batchCode;

    /** 检测时间（用于排序） */
    private Date createTime;

    /** 班级ID */
    private Long[] classId;

    /** 课程ID */
    private Long courseId;

    /** 作业表ID */
    private Long vId;

}
