package com.anyview.entity;

import com.anyview.entity.base.SingleRoleControllable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Entity - 班级信息
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClassEntity extends SingleRoleControllable implements AnyviewEntity {

	/** 班级ID */
	private Long id;

	/** 班级名称 */
	private String name;

	/** 专业ID */
	private Long majorId;

	/** 年级 */
	private Integer year;

	/** 列表查询时,避免n+1查询 */
	private String majorName;

	private String collegeName;

	private String schoolName;

	private Long studentCount;

}
