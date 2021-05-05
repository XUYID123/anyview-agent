package com.anyview.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * xql
 * 返回给前端的作业表-班级做题详情dto
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties({
        "passNumInt",
        "allNumInt"
})
public class SchemeClassDto implements Serializable {

//    private static final long serialVersionUID = 8801879234825687445L;
    /* 班级id */
    private Long cid;
    /* 作业表id */
    private Long vid;
    /* 班级名称 */
    private String className;
    /* 班级人数 */
    private Integer studentAmount;
    /* 已完成题目数 格式：15/28 */
    private String passNum;
    /* 章节情况 */
    private List<String> chapters;

    /**
     * 已完成题目数，方便排序
     */
    private Integer passNumInt;

    /**
     * 题目总数，方便排序
     */
    private Integer allNumInt;

    public SchemeClassDto(Long cid, Long vid, String className, Integer studentAmount, String passNum, List<String> chapters) {
        this.cid = cid;
        this.vid = vid;
        this.className = className;
        this.studentAmount = studentAmount;
        this.passNum = passNum;
        this.chapters = chapters;
    }
}
