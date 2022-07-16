package com.anyview.entity.base;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 单角色控制(只需要角色的id)
 * @author pyc
 * @date 2021/1/25 19:44
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class SingleRoleControllable extends Recoverable {

	/**
	 * 创建日期
	 */
	protected Date createdDate;

	/**
	 * 创建者
	 */
	protected String createdBy;

	/**
	 * 更新日期
	 */
	protected Date updatedDate;

	/**
	 * 更新者
	 */
	protected String updatedBy;

	/**
	 * 创建者id
	 */
	protected Long idOfCreatedBy;

	/**
	 * 更新者id
	 */
	protected Long idOfUpdatedBy;

	@JsonIgnore
	public final Long getIdOfCreatedBy() {
		return idOfCreatedBy;
	}

	@JsonIgnore
	public final Long getIdOfUpdatedBy() {
		return idOfUpdatedBy;
	}
}
