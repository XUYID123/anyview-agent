package com.anyview.entity;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.User;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 学生表(studenttable)对应的实体
 * @author pyc
 */
@EqualsAndHashCode(callSuper = false)
@Data
@JsonIgnoreProperties(value = {
		"password",
		"enabled",
		"loginFailureCount",
		"roleId",
		"lastLoginTime",
})
public class Student extends User implements AnyviewEntity {

	public Student() {
		roleId = EnumConstants.authorityEnum.student.getValue();
	}


	public Student(String name, String username, String password, String email,String sex,Integer state,Long schoolId) {
		super(name, username, password, email);
		this.sex = sex;
		this.state=state;
		this.schoolId=schoolId;
	}

	/** 学生性别 */
	private String sex;

	/** 学生状态 */
	private Integer state;

	/** 登录状态 1为上线，0为下线*/
	private Integer loginStatus;

	/** 登录时长(单位:s)*/
	private Integer onlineTime;

	/** 列表展示时加快查询,避免n+1查询 */
	private String className;

	private String majorName;

	private String schoolName;

	private String collegeName;

	/** 在导入学生excel时用 */
	private Long classId;

}
