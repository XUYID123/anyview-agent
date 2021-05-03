package com.anyview.entity;


import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识点集合(knowledgePointSet) = 系统的课程(SystemCourse)
 */
@Data
@NoArgsConstructor
public class CourseAndSystemCourse implements AnyviewEntity {
	private Long id;

	private Long cid;

	private Long scid;

}
