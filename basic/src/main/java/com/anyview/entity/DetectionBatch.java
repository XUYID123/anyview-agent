package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @Author hwy
 * @Date 2021/5/16
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionBatch implements AnyviewEntity {

    /** 批量检测结果表ID */
    private String id;

    /** 检测方式（0在线，1上传） */
    private Integer type;

    /** 检测批号 */
    private String batchCode;

    /** 检测操作者ID */
    private Long createId;

    /** 检测时间 */
    private Date createTime;

    /** 班级ID（上传检测该项为空） */
    private Long cId;

    /** 课程ID（上传检测该项为空） */
    private Long courseId;

    /** 作业表ID（上传检测该项为空） */
    private Long vId;

    /** 状态（0不可用，1可用） */
    private Integer status;

    /** clear状态（1正在clear中） */
    private Integer isClearing;

    /** 检测状态（1正在检测中） */
    private Integer isDetecting;
}
