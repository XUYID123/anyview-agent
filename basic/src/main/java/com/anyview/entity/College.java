package com.anyview.entity;

import com.anyview.entity.base.SingleRoleControllable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 学院实体
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class College extends SingleRoleControllable implements AnyviewEntity {
	/** 学院ID */
	private Long id;

	/** 学院名称 */
	private String name;

	/** 学校ID */
	private Long schoolId;

	// 避免n+1查询,加快查询速度(列表展示时)
	private String schoolName;

}
