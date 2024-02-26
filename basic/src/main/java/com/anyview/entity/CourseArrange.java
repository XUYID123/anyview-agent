package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import com.anyview.utils.AnyviewSystemUtil;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * 课程编排实体 - (班级id+课程id)唯一
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(value = {
		"thisTerm",
		"classId",
		"courseId",
		"teacherId",
		"enabled",
		"thisTerm"
})
public class CourseArrange extends MultiRoleControllable implements AnyviewEntity {
	/** ID */
	private Long id;

	/** 班级ID */
	private Long classId;

	/** 课程ID */
	private Long courseId;

	/** 老师ID */
	private Long teacherId;

	/** 学期 */
	private String term;

	/** 课程安排对应作业表 */
	private Long schemeId;

	// 避免使用上面级联属性进行列表展示
	private String courseName;

	private String className;

	private String schoolName;

	private String collegeName;

	private String majorName;

	private String teacherName;

	private String schemeNames;

	private Integer isSaveMultipleVersionCode;


	/**
	 * 是否为当前学期的课程编排
	 * @return
	 */
	public final boolean isThisTerm() {
		return Objects.equals(term, AnyviewSystemUtil.getThisTerm());
	}

	/**
	 * 是否为以前学期的课程编排
	 * @return
	 */
	public final boolean isPastTerm() {
		// 课程编排的学期 < 当前学期 , '秋'的unicode码 > '春'的unicode码
		return term.compareTo(AnyviewSystemUtil.getThisTerm()) < 0;
	}

	/**
	 * 是否为未来学期的课程编排
	 * @return
	 */
	public final boolean isFutureTerm() {
		// 课程编排的学期 > 当前学期 , '秋'的unicode码 > '春'的unicode码
		return term.compareTo(AnyviewSystemUtil.getThisTerm()) > 0;
	}
}
