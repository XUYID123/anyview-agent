package com.anyview.entity;


import com.anyview.constants.EnumConstants;
import com.anyview.dto.User;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 教师表(teachertable)对应的实体
 * @author pyc
 */
@EqualsAndHashCode(callSuper = false)
@Data
@JsonIgnoreProperties(value = {
		"password",
		"enabled",
		"loginFailureCount",
		"roleId",
		"lastLoginTime"
})
public class Teacher extends User implements AnyviewEntity {

	public Teacher() {
		roleId = EnumConstants.authorityEnum.teacher.getValue();
	}

	/** 老师性别 */
	private String sex;

	/** 老师所属学院 */
	private Long collegeId;

	// 加快查询(列表展示),避免n+1查询
	private String collegeName;

	private String schoolName;
}
