package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author 23217
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("exercisetable")
public class Exercise {
    @TableId(value = "EID", type = IdType.AUTO)
    private Long eId;
    @TableField("SID")
    private Long sId;
    @TableField("PID")
    private Long pId;
    @TableField("CID")
    private Long cId;
    @TableField("VID")
    private Long vId;
    @TableField("Kind")
    private Integer kind;
    @TableField("EContent")
    private String eContent;
    @TableField("firstPastCode")
    private String firstPastCode;
    @TableField("EComment")
    private String eComment;
    @TableField("AccumTime")
    private Float accumTime;
    @TableField("Score")
    private Float score;
    @TableField("RunErrCount")
    private Integer runErrCount;
    @TableField("RunRightCount")
    private Integer runRightCount;
    @TableField("CmpCount")
    private Integer cmpCount;
    @TableField("CmpRightCount")
    private Integer cmpRightCount;
    @TableField("CmpErrorCount")
    private Integer cmpErrorCount;
    @TableField("FirstPastTime")
    private String firstPastTime;
    @TableField("LastTime")
    private String lastTime;
    @TableField("CreateTime")
    private String createTime;
    @TableLogic(value = "Enabled")
    private Integer enabled;
    @TableField("qualityScore")
    private Float qualityScore;
    @TableField("processScore")
    private Float processScore;
    @TableField("lastPastCode")
    private String lastPastCode;
    @TableField("RightDataCount")
    private Integer rightDataCount;
    @TableField("ErrorDataCount")
    private Integer errorDataCount;
    @TableField("errorOrder")
    private String errorOrder;
    @TableField("breakpoints")
    private String breakpoints;
    @TableField("watchpoints")
    private String watchpoints;
    @TableField("ExceptionCount")
    private Integer exceptionCount;
    @TableField("ManualQualityScore")
    private Integer manualQualityScore;
    @TableField("ManualProcessScore")
    private Integer manualProcessScore;
    @TableField("randomUpdateTime")
    private Date randomUpdateTime;
    @TableField("random")
    private Long random;
    @TableField("ExerciseStatus")
    private Integer exerciseStatus;
    @TableField("examCode")
    private String examCode;
    @TableField("commentStatus")
    private Integer commentStatus;
    private Integer maximumSimilarity;
    private Long mostSimilarVersion;
}
