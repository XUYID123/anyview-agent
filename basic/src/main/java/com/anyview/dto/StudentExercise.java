package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @Author 用于测验情况学生做题情况数据展示
 * @create 2020/7/28 0:01
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StudentExercise implements Serializable {

	/** id */
	private Long id;

	/** 班级id */
	private Long classId;

	/** 班级名 */
	private String className;

	/** 学生姓名 */
	private String name;

	/** 学生登陆状态 0-离线 1-在线 */
	private Integer LoginStatus;

	/** 学生登录用户名/学号 */
	private String sno;

	/** 已完成题数 */
	private int completedNum;

	/** 已获得分数 */
	private float totalScore;

	/** 做题id */
	private Long[] exerciseId;

	/** 作业表题目对应情况 0-未开始 1-进行中 2-已通过 */
	private Integer[] exerciseStatus;

	/*=============== 非数据库字段 ===============*/

	/**
	 * 学生测验状态:<br/>
	 * 0-离线 <br/>
	 * 1-缺考 <br/>
	 * 2-进行中 <br/>
	 * 3-已提交
	 */
	private Integer studentExamStatus;

	/** IP地址 */
	private String ipAddress;
}
