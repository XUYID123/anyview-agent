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
public class DetectionBatchDto {

    /** 检测批号 */
    private String batchCode;

    /** 检测时间（用于排序） */
    private Date createTime;

    /** 班级名称 */
    private String[] cName;

    /** 课程名称 */
    private String courseName;

    /** 作业表名称 */
    private String vName;

    /** 状态（0不可用，1可用）*/
    private Integer status;

    /** clear状态（1正在clear中） */
    private Integer isClearing;

    /** 检测状态（1正在检测中） */
    private Integer isDetecting;

}
