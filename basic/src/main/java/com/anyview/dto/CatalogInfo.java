package com.anyview.dto;

import com.anyview.entity.AnyviewEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 储存虚拟目录和题目名称的类
 * 前五个字段来源于schemeContent表 后几个字段来源于exercise表
 *
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class CatalogInfo implements AnyviewEntity {
    private static final long serialVersionUID = 1L;
    /** 作业表ID*/
    private Integer vid;
    /** 原题ID */
    private Integer pid;
    /** 章名 */
    private String chapName;
    /**  题目名 */
    private String pName;
    /**  开始时间 */
    private Date startTime;
    /** 结束时间 */
    private Date finishTime;
    /** 题目难度 */
    private double difficulty;

    /**  编辑过后,习题内容的ID */
    private Long eid;

    /** 分值 */
    private Double score;

    /** 运行结果 */
    private Integer exerciseStatus;

    /** 运行错误次数 */
    private Integer runErrCount;
    /** 编译次数 */
    private Integer cmpCount;
    /** 编译正确次数 */
    private Integer cmpRightCount;
    /**  编译错误次数 */
    private Integer cmpErrorCount;
    /** 首次通过时间 */
    private Date firstPastTime;
    /** 最后提交时间 */
    private Date lastTime;
    /** 更新时间 */
    private Date updateTime;

    /** 题目介绍 */
    private String PMemo;

    /** 做题时间（以秒为单位） */
    private int accumTime;

    /** 教师批注状态 */
    private Integer commentStatus;
    /** 教师批注 */
    private String comment;
    /** 最高相似度 */
    private  Long  maximumSimilarity;


    public CatalogInfo(Integer pid, String chapName, String pName, Double score, Date startTime, Date finishTime,
                       Date updateTime) {
        this.pid = pid;
        this.chapName = chapName;
        this.pName = pName;
        this.startTime = startTime;
        this.finishTime = finishTime;
        this.score = score;
        this.updateTime = updateTime;
    }

     @Override
    public String toString() {
        return "CatalogInfo [vid=" + vid + ", pid=" + pid + ", chapName=" + chapName + ", pName=" + pName
                + ", startTime=" + startTime + ", finishTime=" + finishTime + ", eid=" + eid + ", score=" + score
                + ", exerciseStatus=" + exerciseStatus + ", runErrCount=" + runErrCount + ", cmpCount=" + cmpCount
                + ", cmpRightCount=" + cmpRightCount + ", cmpErrorCount=" + cmpErrorCount + ", firstPastTime="
                + firstPastTime + ", lastTime=" + lastTime + ", updateTime=" + updateTime + "]";
    }

}