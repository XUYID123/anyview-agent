package com.anyview.entity;


import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 章
 * @author nbzw
 */
@Data
@NoArgsConstructor
public class Chapter implements AnyviewEntity {

	/** id */
	private Long id;
	/** 章的编号 */
	private String number;
	/** 章的名称 */
	private String name;
	/** 所属课程的id */
	private Long systemCourseId;
	/** 章的概述 */
	private String summarize;
	/** 章的别名 */
	private String anotherName;
	/** 要求掌握程度 */
	private Integer requiredOfMastery;
	/** 难度 */
	private Integer degreeOfDifficulty;
	/** 备注 */
	private String remark;
	/** 节列表 */
    private List<Section> sectionList;

}
