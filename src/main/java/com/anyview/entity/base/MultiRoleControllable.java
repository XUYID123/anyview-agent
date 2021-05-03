package com.anyview.entity.base;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 多角色控制(需要角色的权限id以及在表上的id)
 * @author pyc
 * @date 2021/1/25 19:47
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class MultiRoleControllable extends SingleRoleControllable {

	/**
	 * 创建者id
	 */
	protected Long roleIdOfCreatedBy;

	/**
	 * 更新者id
	 */
	protected Long roleIdOfUpdatedBy;

	@JsonIgnore
	public final Long getRoleIdOfCreatedBy() {
		return roleIdOfCreatedBy;
	}

	@JsonIgnore
	public final Long getRoleIdOfUpdatedBy() {
		return roleIdOfUpdatedBy;
	}
}
