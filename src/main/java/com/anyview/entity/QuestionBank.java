package com.anyview.entity;

import com.anyview.constants.EnumConstants;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 题库实体
 * @author pyc
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(value = {
		"createPersonId",
		"createPersonRoleId",
		"updatePersonId",
		"updatePersonRoleId",
		"schoolManagerBank",
		"teacherBank"
})
public class QuestionBank implements AnyviewEntity {
	/** ID */
	private Long id;

	/** 题库名称 */
	private String name;

	/** 所属学校id */
	private Long schoolId;

	/** 课程id */
	private Long courseId;

	/** 公开级别 */
	private Integer publicLevel;

	/** 创建者 */
	private String createdBy;

	/** 创建日期 */
	private Date createdDate;

	/** 更新者 */
	private String updatedBy;

	/** 更新日期 */
	private Date updatedDate;

	/** 删除标志位 */
	private Boolean enabled;

	/** 创建者的roleId */
	private Long createPersonRoleId;

	/** 创建者的id(管理员/教师的主键id) */
	private Long createPersonId;

	/** 更新者的roleId */
	private Long updatePersonRoleId;

	/** 更新者的id(管理员/教师的主键id) */
	private Long updatePersonId;

	/** 题库包含的题目数量 */
	private Integer questionCount;

	/** 课程名字 */
	private String courseName;

	/** 是否可写 */
	private Boolean isWritable;

	/** 对于部分公开而言 公开的大学列表 */
	private String specificSchools;

	private String schoolIdsString;

	private List<String> schoolIds;

	public boolean isSuperManagerBank() {
		return Objects.equals(createPersonRoleId, EnumConstants.authorityEnum.superManager.getValue());
	}

	public boolean isSchoolManagerBank() {
		return Objects.equals(createPersonRoleId, EnumConstants.authorityEnum.schoolManager.getValue());
	}

	public boolean isTeacherBank() {
		return Objects.equals(createPersonRoleId, EnumConstants.authorityEnum.teacher.getValue());
	}
}
