package com.anyview.entity;


import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity - 用户权限
 */
@Data
@NoArgsConstructor
public class SystemUserAcls implements AnyviewEntity {

	/** 用户id */
	private Long id;

	/** AclId */
	private Long aclId;

	/** roleId */
	private Long roleId;

}
