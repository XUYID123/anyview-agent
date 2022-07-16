package com.anyview.dto;

import com.anyview.constants.EnumConstants;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 简化权限判断代码的一个工具类, 减少代码量并进行权限的快速判断
 * @author pyc
 * @date 2021/1/23 23:18
 */
public class AnyviewRole {

	private static final Map<Long, AnyviewRole> map = new HashMap<>();

	static {
		for (EnumConstants.authorityEnum roleEnum : EnumConstants.authorityEnum.values()) {
			map.put(roleEnum.getValue(), new AnyviewRole(roleEnum.getValue()));
		}
	}

	public static AnyviewRole as(Long roleId) {
		AnyviewRole role = map.get(roleId);
		if (role == null) {
			throw new IllegalArgumentException("roleId is " + roleId + ", can't get instance of AnyviewRole");
		}
		return role;
	}

	private final boolean res1;
	private final boolean res2;
	private final boolean res3;
	private final boolean res4;

	private AnyviewRole(Long roleId) {
		res1 = Objects.equals(EnumConstants.authorityEnum.superManager.getValue(), roleId);
		res2 = Objects.equals(EnumConstants.authorityEnum.schoolManager.getValue(), roleId);
		res3 = Objects.equals(EnumConstants.authorityEnum.teacher.getValue(), roleId);
		res4 = Objects.equals(EnumConstants.authorityEnum.student.getValue(), roleId);
	}

	public boolean isManager() {
		return isSuperManager() || isSchoolManager();
	}

	public boolean isSuperManager() {
		return res1;
	}

	public boolean isSchoolManager() {
		return res2;
	}

	public boolean isTeacher() {
		return res3;
	}

	public boolean isStudent() {
		return res4;
	}
}
