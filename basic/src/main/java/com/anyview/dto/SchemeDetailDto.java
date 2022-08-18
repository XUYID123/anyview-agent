package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author jingshanccc
 * @description: 批改作业-按作业表-作业表详情，应该会替代做题情况的SchemeDetail
 * @create: 2020-09-23 16:38
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SchemeDetailDto implements Serializable {

	private static final long serialVersionUID = -2678482431870780850L;

	/** 题目id **/
	private Long PID;

	/** 作业表id **/
	private Long VID;

	/** 题目编号 **/
	private String VPName;

	/** 简介 **/
	private String subject;

	/** 系统答案 **/
	private String stdAnswer;

	/** 章节 **/
	private String VChapName;

	/** 难度 **/
	private Integer difficulty;

	/** 已完成人数 **/
	private Integer passNum;

	/** 已完成同学,存在没人完成 因此需要初始值避免前端值为空 **/
	/** 平均编译正确次数 **/
	private Float compRightAvg = 0f;

	/** 平均编译错误次数 **/
	private Float compErrorAvg= 0f;

	/** 平均运行正确次数 **/
	private Float runRightAvg= 0f;

	/** 平均运行错误次数 **/
	private Float runErrorAvg = 0f;

	/** 平均做题时长（秒） **/
	private Long accumTimeAvg = 0L;

	/** 所有同学 **/
	/** 平均编译正确次数 **/
	private Float allCompRightAvg;

	/** 平均编译错误次数 **/
	private Float allCompErrorAvg;

	/** 平均运行正确次数 **/
	private Float allRunRightAvg;

	/** 平均运行错误次数 **/
	private Float allRunErrorAvg;

	/** 平均做题时长 **/
	private Long allAccumTimeAvg;


}
