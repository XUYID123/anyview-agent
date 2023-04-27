package com.anyview.entity;

import com.anyview.dto.CatalogInfo;
import com.anyview.entity.base.MultiRoleControllable;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(value = {
		"enabled",
		"schoolManagerTable",
		"superManagerTable",
		"teacherTable"
})
@AllArgsConstructor
public class Scheme extends MultiRoleControllable {

	/** 作业表ID */
	private Long id;

	/** 作业表名 */
	private String name;

	/** 作业表类型 */
	private Integer type;

	/** 作业表中题目类型 1-编程题 2-练习题 3-实验题 */
	private Integer questionType;

	/** 课程id */
	private Long courseId;

	/** 级别： 0，完全保密  1，公开特定学校  2，完全公开  3. 本校公开*/
	private Integer publicLevel;

	/** 状态: 0，停用  1，启用 */
	private Integer status;

	/** 作业表的题目数量 */
	private Long questionCount;

	/** 课程名 **/
	private String courseName;

	/** 学院名 **/
	private String collegeName;

	/** 学校名 **/
	private String schoolName;

	/** 学校id **/
	private Long schoolId;

	/** 对于部分公开而言 公开的大学列表 */
	private String specificSchools;

	private String schoolIdsString;

	private List<Long> schoolIds;

	/** 包含学生做题信息等内容 */
	private List<CatalogInfo> catalogs;

    /** 是否可写 */
    private Boolean isWritable;

	/** 完成题目数 */
	private Integer passNum;

	/** 章节数 */
	private Integer totalChapterNum;

	/** 总题目数 */
	private Integer totalExerciseNum;

	/** 班级id(用于处理学生在多个班级下，各班级关联相同作业表) */
	private Long classId;

	/**
	 * 当被安排到课程时的学期
	 */
	private String term;

	/**该作业表是否有新评语，*/
	private Integer newCommentNum;

	/** 练习题id */
	private Integer practiceId;


}
