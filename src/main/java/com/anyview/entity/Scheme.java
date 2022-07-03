package com.anyview.entity;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.CatalogInfo;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;
import java.util.Objects;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(value = {
		"enabled",
		"schoolManagerTable",
		"superManagerTable",
		"teacherTable"
})
@AllArgsConstructor
public class Scheme implements AnyviewEntity {

	/** 作业表ID */
	private Long id;

	/** 作业表名 */
	private String name;

	/** 作业表类型 */
	private Integer type;

	/** 课程id */
	private Long courseId;

	/** 级别： 0，完全保密  1，本校公开  2，完全公开 */
	private Integer publicLevel;

	/** 状态: 0，停用  1，启用 */
	private Integer status;

	/** 创建者 */
	private String createdBy;

	/** 创建时间 */
	private Date createdDate;

	/** 更新者 */
	private String updatedBy;

	/** 更新时间 */
	private Date updatedDate;

	/** 是否删除 */
	private Boolean enabled;

	/** 创建者的roleId */
	private Long createPersonRoleId;

	/** 创建者的id(管理员/教师的主键id) */
	private Long createPersonId;

	/** 作业表的题目数量 */
	private Long questionCount;

	/** 课程名 **/
	private String courseName;

	/** 学院名 **/
	private String collegeName;

	/** 学校名 **/
	private String schoolName;

	/** 学校id **/
	private Long schoolId;

	/** 创建者的roleId */
	private Long updatePersonRoleId;

	/** 创建者的id(管理员/教师的主键id) */
	private Long updatePersonId;

	/** 包含学生做题信息等内容 */
	private List<CatalogInfo> catalogs;

	/** 管理权限 **/
	private Boolean manageable;

	/** 完成题目数 */
	private Integer passNum;

	/** 章节数 */
	private Integer totalChapterNum;

	/** 总题目数 */
	private Integer totalExerciseNum;

	/** 班级id(用于处理学生在多个班级下，各班级关联相同作业表) */
	private Long classId;

	/**
	 * 当被安排到课程时的学期
	 */
	private String term;

	/**该作业表是否有新评语，*/
	private Integer newCommentNum;

	/** 练习题id */
	private Integer practiceId;

	public boolean isSuperManagerTable() {
		return Objects.equals(createPersonRoleId, EnumConstants.authorityEnum.superManager.getValue());
	}

	public boolean isSchoolManagerTable() {
		return Objects.equals(createPersonRoleId, EnumConstants.authorityEnum.schoolManager.getValue());
	}

	public boolean isTeacherTable() {
		return Objects.equals(createPersonRoleId, EnumConstants.authorityEnum.teacher.getValue());
	}

}
