package com.anyview.entity;


import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class Section implements AnyviewEntity {

	/** id
	 *
	 */
	private Long id;

	/** 节的编号
	 *
	 */
	private String number;

	/** 节的名字
	 *
	 */
	private String name;
	/** 所属章的id
	 *
	 */
	private Long chapterId;
	/** 概述 */
	/** 概述
	 *
	 */
	private String summarize;

	/** 别名
	 *
	 */
	private String anotherName;

	/** 要求掌握程度
	 *
	 */
	private Integer requiredOfMastery;

	/** 难度
	 *
	 */
	private Integer degreeOfDifficulty;

	/** 备注
	 *
	 */
	private String remark;

	/** 知识点列表
	 *
	 */
	private List<KnowledgePoint> knowledgePointList;
}
