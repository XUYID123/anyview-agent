package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import com.anyview.entity.base.SingleRoleControllable;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Date;


/**
 * 学校实体
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@JsonIgnoreProperties(value = {
		"enabled"
})
public class School extends MultiRoleControllable implements AnyviewEntity {
	/** 学校ID */
	private Long id;

	/** 学校标识码 */
	private String code;

	/** 学校名称 */
	private String name;

}
