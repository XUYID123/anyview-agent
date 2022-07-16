package com.anyview.entity;

import lombok.Data;

/**
 * 实验题旁边除了subject以外的作业
 * @author fzw
 * @date 2022-05-24 20:05
 */

@Data
public class LabQuestionWork {

    private Long id;

    private Long labQuestionId;

    private String name;

    private String content;
}
