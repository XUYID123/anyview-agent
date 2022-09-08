package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Makonike
 * @date 2022-05-14 13:58
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionKnowledgePoint {

    private Long practiceQuestionId;

    /** 知识点id **/
    private Integer pointId;

    /** 权重 **/
    private Integer weight;
}
