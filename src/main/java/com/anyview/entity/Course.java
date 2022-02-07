package com.anyview.entity;

import com.anyview.entity.base.SingleRoleControllable;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * 课程实体
 * @author pyc
 */
@Data
@NoArgsConstructor
public class Course extends SingleRoleControllable implements AnyviewEntity{
	/** 课程ID */
	private Long id;

	/** 课程名称 */
	private String name;

	/** 学院ID */
	private Long collegeId;

	// 避免n+1查询,加快查询速度(列表展示时)
	private String collegeName;

	private String schoolName;

	/**
	 * 系统课程名称
	 */
	private String systemCourseName;

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		Course course = (Course) o;
		return Objects.equals(id, course.id) && Objects.equals(name, course.name);
	}
}
