package com.anyview.entity;


import com.anyview.entity.base.SingleRoleControllable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 专业
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class Major extends SingleRoleControllable implements AnyviewEntity {
	/** 专业ID */
	private Long id;

	/** 专业名称 */
	private String name;

	/** 学院ID */
	private Long collegeId;

	// 避免n+1查询,加快查询速度(列表展示时)
	private String collegeName;

	private String schoolName;

}
