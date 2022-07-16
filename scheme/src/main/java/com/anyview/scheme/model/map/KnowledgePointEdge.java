package com.anyview.scheme.model.map;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识点地图的边
 * @author fzw
 * 注意：和knowledgePointRelation有映射关系
 * @date 2021-11-23 15:15
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class KnowledgePointEdge {

    /** 知识点number */
    @JsonProperty("source")
    private Long afterLearnId;

    /** 需要先学的知识点number */
    @JsonProperty("target")
    private Long beforeLearnId;
}
