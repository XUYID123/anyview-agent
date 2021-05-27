package com.anyview.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 在线批量检测信息详情dto
 * @Author hwy
 * @Date 2021/5/27
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionBatchDetailDto {

    /** 批量检测结果表ID */
    private String id;

    /** 检测方式 */
    private Integer type;

    /** 检测批号 */
    private String batchCode;

    /** 检测操作者ID */
    private Long createId;

    /** 检测时间 */
    private Date createTime;

    /** 班级ID */
    private Long cId;

    /** 课程ID */
    private Long courseId;

    /** 作业表ID */
    private Long vId;

    /** 班级名称 */
    private String cName;

    /** 课程名称 */
    private String courseName;

    /** 作业表名称 */
    private String vName;

}
