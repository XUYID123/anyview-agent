package com.anyview.scheme.model.map;

import com.anyview.entity.KnowledgePointRelation;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 知识点地图的边
 * @author fzw
 * @date 2021-11-23 15:15
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class KnowledgePointEdge {

    /** 知识点number */
    @JsonProperty("source")
    private Long id;

    /** 需要先学的知识点number */
    @JsonProperty("target")
    private Long beforeLearnId;
}
