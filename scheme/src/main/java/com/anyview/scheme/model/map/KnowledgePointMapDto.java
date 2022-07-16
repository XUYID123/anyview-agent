package com.anyview.scheme.model.map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 知识点地图，要传输给前端的dto
 * @author fzw
 * @date 2021-11-26 9:39
 */
@Data
@AllArgsConstructor
@NoArgsConstructor

public class KnowledgePointMapDto {

    /** 图的节点 */
    private List<KnowledgePointNode> nodes;

    /** 图的边 */
    private List<KnowledgePointEdge> edges;

}
