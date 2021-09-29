package com.anyview.entity;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.FileDto;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 题目实体
 * @author pyc
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(value = {
		"enabled",
		"content",
		"teacherQuestion",
		"schoolManagerQuestion",
		"createPersonId",
		"createPersonRoleId",
		"updatePersonId",
		"updatePersonRoleId",
})
public class Question implements AnyviewEntity {

	private static final long serialVersionUID = -3315407843643487283L;

	/** ID */
	private Long id;

	/** 题目名称 */
	private String name;

	/** 章节 */
	private Integer chapter;

	/** 公开级别 */
	private Integer publicLevel;

	/** 难度 */
	private Integer difficulty;

	/** 题目类型 */
	private Integer type;

	/** 编程语言类型 */
	private Integer language;

	/** 备注 */
	private String remark;

	/** 是否递归 */
	private Integer isRecursion;

	/** 题库ID */
	private Long bankId;

	/** 题目内容 */
	private String content;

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

	/** 题目描述 , 对应Excel文件中Sheet: subject的内容 , 不再通过解析content属性获取 */
	private String subject;

	/** 题目的标准答案, 对应Stds.cpp文件的内容 , 不再通过解析content属性获取 */
	private String stdAnswer;

	/** 题目的学生答案模板 , 对应Excel文件中Sheet: head的内容 , 不再通过解析content属性获取 */
	private String stuAnswer;

	/** 创建者的roleId */
	private Long createPersonRoleId;

	/** 创建者的id(管理员/教师的主键id) */
	private Long createPersonId;

	/** 更新者的roleId */
	private Long updatePersonRoleId;

	/** 更新者的id(管理员/教师的主键id) */
	private Long updatePersonId;

	/**
	 * 所属题库的名字
	 */
	private String questionBankName;

	/**
	 * 使用GROUP_CONCAT()函数将题目关联的作业表的名字放入该成员变量(以逗号隔开)
	 */
	private String schemeNames;

	/**
	 * 使用GROUP_CONCAT()函数将题目关联的知识点的名字放入该成员变量(以分号隔开)
	 */
	private String knowledgePointNames;

	/**
	 *
	 */
	private List<KnowledgePoint> knowledgePointList;

	/**
	 * 使用GROUP_CONCAT()函数将题目关联的知识点的名字放入该成员变量(以分号隔开)
	 */
	private String specificSchools;

	/**
	 * 文件内容
	 */
	private List<FileDto> files;

	/**
	 * 接收知识点的名字和编号 用于写入excel
	 */
	private String numberAndNameOfKnowledgePoints;

	/**
	 *分数
	 */
	private Float score;

	/** 是否被选中 */
	private Boolean selected;

	/** 题目公开学校的id字符串，逗号“,”做分割符*/
	private String schoolIdsString;

	/** 题目公开学校的id字符串，逗号“,”做分割符*/
	private List<String> schoolIds;

	public boolean isSuperManagerQuestion() {
		return Objects.equals(createPersonRoleId, EnumConstants.authorityEnum.superManager.getValue());
	}

	public boolean isSchoolManagerQuestion() {
		return Objects.equals(createPersonRoleId, EnumConstants.authorityEnum.schoolManager.getValue());
	}

	public boolean isTeacherQuestion() {
		return Objects.equals(createPersonRoleId, EnumConstants.authorityEnum.teacher.getValue());
	}

	/**
	 * toString 不包含 {@link #content}
	 * @return
	 */
	@Override
	public String toString() {
		return "Question{" +
			   "id=" + id +
			   ", name='" + name + '\'' +
			   ", chapter='" + chapter + '\'' +
			   ", public_level=" + publicLevel +
			   ", difficulty=" + difficulty +
			   ", type=" + type +
			   ", remark='" + remark + '\'' +
			   ", bankId=" + bankId +
			   ", createdBy='" + createdBy + '\'' +
			   ", createdDate=" + createdDate +
			   ", updatedBy='" + updatedBy + '\'' +
			   ", updatedDate=" + updatedDate +
			   ", enabled=" + enabled +
			   ", subject='" + subject + '\'' +
			   ", stdAnswer='" + stdAnswer + '\'' +
			   ", stuAnswer='" + stuAnswer + '\'' +
			   ", createPersonRoleId=" + createPersonRoleId +
			   ", createPersonId=" + createPersonId +
			   ", questionBankName='" + questionBankName + '\'' +
			   ", schemeNames='" + schemeNames + '\'' +
			   ", knowledgePointNames='" + knowledgePointNames + '\'' +
			   ",specificSchools='" + specificSchools + '\'' +
			   '}';
	}
}
