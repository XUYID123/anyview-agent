package com.anyview.entity;

import com.anyview.constants.EnumConstants;
import com.anyview.entity.base.MultiRoleControllable;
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
public class QuestionBank extends MultiRoleControllable {
	/** ID */
	private Long id;

	/** 题库名称 */
	private String name;

	/** 所属学校id */
	private Long schoolId;

	/** 如果是教师，前端接收到的课程id*/
	private Long courseId;

	/** 课程id */
	private Long systemCourseId;

    /** 所属系统课程名称 */
    private String systemCourseName;

	/** 公开级别 */
	private Integer publicLevel;

	/** 题库包含的题目数量 */
	private Integer questionCount;

	/** 是否可写 */
	private Boolean isWritable;

	/** 对于部分公开而言 公开的大学列表 */
	private String specificSchools;

	private String schoolIdsString;

	private List<String> schoolIds;

	/** 题库类型 1编程题 2练习题*/
	private Integer kind;



}
