package com.anyview.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity - ccs - 课程编排-作业表关系表
 */
@Data
@NoArgsConstructor
public class CourseArrangeAndScheme implements AnyviewEntity {

	/** ID */
	private Long id;

	/** 课程编排ID */
	private Long courseArrangeId;

	/** 作业表ID */
	private Long schemeId;

	/** 班级ID */
	private Long classId;

	/** 删除标志位 */
	private Boolean enabled;

	/** 课程id */
	private Long courseId;

	/** 教师id */
	private Long teacherId;

	public CourseArrangeAndScheme(
			Long courseArrangeId,
			Long classId,
			Long schemeId
	) {
		this.courseArrangeId = courseArrangeId;
		this.classId = classId;
		this.schemeId = schemeId;
	}

	// 作业表
	Scheme scheme;

	CourseArrange courseArrange;

	Course course;

	ClassEntity classEntity;
}
