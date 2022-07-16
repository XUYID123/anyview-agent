package com.anyview.exercise.vo;

import lombok.Data;

import java.util.List;

/**
 * 学生首页作业表教师批注vo对象
 *
 * @author wjh
 * @date 2021/11/20 19:10
 * @Package com.anyview.exercise.vo
 */
@Data
public class SchemeCommentVo {
    /**
     * 作业表id
     */
    private Integer vId;
    /**
     * 该作业表的评论数量
     */
    private Integer commentNum;
    /**
     * 被教师批注的具体的题目
     */
    private List<Long> eIdList;
}
