package com.anyview.entity;

import com.anyview.dto.User;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 管理员表(managertable)对应的实体,管理员包括超级管理员(admin)、校级管理员(schoolManager)
 * @author pyc
 */
@EqualsAndHashCode(callSuper = false)
@Data
@NoArgsConstructor
@JsonIgnoreProperties(value = {
		"password",
		"enabled",
		"loginFailureCount",
		"roleId",
		"lastLoginTime"
})
public class Manager extends User implements AnyviewEntity {
	// 列表展示,加快查询,避免n+1查询
	private String schoolName;
}
