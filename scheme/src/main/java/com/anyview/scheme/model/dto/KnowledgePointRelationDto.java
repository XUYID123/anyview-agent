package com.anyview.scheme.model.dto;

import com.anyview.entity.KnowledgePoint;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 知识点关系dto
 * 包含知识点先修和后修知识点
 * 用于查询知识点先修和后修关系时返回的数据
 * @author fzw
 * @date 2021-11-27 11:22
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class KnowledgePointRelationDto {

    List<KnowledgePoint> beforeLearnKnowledgePoint;

    List<KnowledgePoint> afterLearnKnowledgePoint;

}
