package com.anyview.entity;

import com.anyview.constants.ExamplanEnum;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;
import java.util.List;

/**
 * Entity - 考试编排
 * @author zzq
 * @version 1.0
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExamPlan implements AnyviewEntity {

	/** 考试编排ID */
	private Long epId;

	/** 考试名称 */
	private String epName;

	/**
	 * 创建者角色id
	 */
	private Long createPersonRoleId;

	/**
	 * 创建者id
	 */
	private Long createPersonId;

	/** 课程ID */
	private Long courseId;

	/** 测验题目表id（也就是作业表ID）
	 * 	若不加@JsonProperty，jackson序列化时会将vId序列化成vid
	 * */
	@JsonProperty("vId")
	private Long vId;

	/** 考试持续时间 */
	private Integer duration;

	/** 考试开始时间 */
	private Date startTime;

	/** 类型 0手动 1自动 */
	private Integer kind;

	/** 考试状态 0 进行中 1准备 2未开始 3已结束 */
	private Integer examStatus = 2;

	/** 操作 0准备 1开始 2延时 3结束  4批改*/
	private Integer operation;

	/** 已进行时间 */
	private Integer doneTime;

	/** 创建日期 */
	private Date createDate;

	/** 更新者 */
	private String updatePerson;

	/** 更新日期 */
	private Date updateDate;

	/** 删除标志位 */
	@JsonIgnore
	private Boolean enabled = true;

	/** 测验准备开始时间 */
	private Date preparedStartTime;

	/** 更新者id */
	private Long updatePersonId;

	/** 更新者角色id */
	private Long updatePersonRoleId;

	/** 是否开启考试模式 */
	private Long strictExam;

/***********以下非表字段************/

	/**测验题目表名*/
	private String schemeName;

	/**测验班级名数组*/
	private String classesName;

	/**班级id用于学生前端学生对应当场测验的班级*/
	private Long classId;

	/**课程名*/
	private String courseName;

	/**题数*/
	private Integer questionNum;

	/**一场测样所对应的所有classIds,用字符串类型时为了少查一次库*/
	private String classIds;

	@JsonIgnore
	public boolean isAutoStart() {
		return ExamplanEnum.kindEnum.automatic.getValue().equals(kind);
	}

	@JsonIgnore
	public boolean isNoStartStatus() {
		return ExamplanEnum.ExamStatusEnum.notStarted.getValue().equals(examStatus);
	}

	@JsonIgnore
	public boolean isPrepareStatus() {
		return ExamplanEnum.ExamStatusEnum.prepare.getValue().equals(examStatus);
	}

	@JsonIgnore
	public boolean isStartingStatus() {
		return ExamplanEnum.ExamStatusEnum.starting.getValue().equals(examStatus);
	}

	/**
	 * 是否需要更新已进行时间
	 * @return
	 */
	@JsonIgnore
	public boolean isNeedUpdateDoneTime() {
		return  !ExamplanEnum.ExamStatusEnum.notStarted.getValue().equals(examStatus)
				&& !ExamplanEnum.ExamStatusEnum.prepare.getValue().equals(examStatus);
	}

}
