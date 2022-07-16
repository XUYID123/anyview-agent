package com.anyview.entity;


import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 知识点对象
 * @author nbzw
 */
@Data
@NoArgsConstructor
public class KnowledgePoint implements AnyviewEntity {

	/** id */
	@ExcelIgnore
	private Long id;
	/** 知识点编号 */
	@ExcelProperty("知识点编号")
	private String number;
	/** 知识点名称 */
	@ExcelProperty("知识点名称")
	private String name;
	/** 知识点所属节id */
	@ExcelIgnore
	private Long sectionId;
	/** 知识点所属章id */
	@ExcelIgnore
	private Long chapterId;
	/** 知识点定义 */
	@ExcelIgnore
	private String definition;
	/** 知识点别名 */
	@ExcelIgnore
	private String anotherName;
	/** 知识点要求掌握程度 */
	@ExcelIgnore
	private Integer requiredOfMastery;
	/** 知识点难度等级 */
	@ExcelIgnore
	private Integer degreeOfDifficulty;
	/** 知识点备注 */
	@ExcelIgnore
	private String remark;
	/** 知识点在体重所占权重 */
	@ExcelProperty("权重")
	private Double weight;
	/** 课程名 */
	@ExcelIgnore
	private String courseName;
	/** 章名 */
	@ExcelIgnore
	private String chapterName;
	/** 小节名 */
	@ExcelIgnore
	private String sectionName;
	/**关联题目数量*/
	@ExcelIgnore
	private Integer relationNum;
	/** 先修知识点 */
	private List<String> beforeLearnKnowledgePointNames;
}
