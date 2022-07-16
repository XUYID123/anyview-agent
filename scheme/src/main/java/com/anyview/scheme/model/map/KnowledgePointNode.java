package com.anyview.scheme.model.map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识点地图的节点
 * @author fzw
 * @date 2021-11-26 15:19
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class KnowledgePointNode{
    /** id */
    private Long id;
    /** 知识点编号 */
    private String number;
    /** 知识点名称 */
    private String name;
    /** 知识点定义 */
    private String definition;
    /** 知识点别名 */
    private String anotherName;
    /** 知识点要求掌握程度 */
    private Integer requiredOfMastery;
    /** 知识点难度等级 */
    private Integer degreeOfDifficulty;
    /** 知识点备注 */
    private String remark;
    /** 章名 */
    private String chapterName;
    /** 小节名 */
    private String sectionName;
}

