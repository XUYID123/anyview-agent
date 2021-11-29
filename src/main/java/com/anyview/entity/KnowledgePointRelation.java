package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识点关系
 * @author fzw
 * @date 2021-11-23 15:27
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class KnowledgePointRelation {

    /** 知识点number */
    private Long afterLearnId;

    /** 需要先学的知识点number */
    private Long beforeLearnId;
}
