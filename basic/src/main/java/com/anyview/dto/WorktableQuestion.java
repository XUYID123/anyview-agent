package com.anyview.dto;

import com.anyview.entity.Exercise;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @Author 作业表里题目的内容，用于测验中页面显示
 * @create 2020/7/27 22:50
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorktableQuestion implements Serializable {
	/** 题目ID */
	private Long pId;

	/** 题目名称 */
	private String pName;

	/** 简介 */
	private String pMemo;

	/** 分数 */
	private Float score;

	/**
	 * 题目描述
	 */
	private String subject;

	/**
	 * 难度
	 */
	private Integer degree;

	/**
	 * 编译正确次数
	 */
	private float cmpRightAvg;

	/**
	 * 总编译错误次数
	 */
	private float cmpErrorAvg;

	/**
	 *	总运行正确次数
	 */
	private float runRightAvg;

	/**
	 *	总运行错误次数
	 */
	private float runErrorAvg;

	/**
	 * 平均做题时间
	 */
	private long timeAvg;

	/**
	 * 计算数据
	 * @param exercise
	 */
	@JsonIgnore
	public void countData(Exercise exercise) {
		cmpRightAvg += exercise.getCmpRightCount();
		cmpErrorAvg += exercise.getCmpErrorCount();
		runRightAvg += exercise.getRunRightCount();
		runErrorAvg += exercise.getRunErrCount();
		if(null != exercise.getAccumTime()) {
			timeAvg += exercise.getAccumTime();
		}
	}

	/**
	 * 计算平均值
	 * @param studentNum
	 */
	@JsonIgnore
	public void countAvg(int studentNum) {
		if(studentNum == 0) {
			cmpRightAvg = 0;
			cmpErrorAvg = 0;
			runRightAvg = 0;
			runErrorAvg = 0;
			timeAvg = 0;
		} else {
			cmpRightAvg /= studentNum;
			cmpErrorAvg /= studentNum;
			runRightAvg /= studentNum;
			runErrorAvg /= studentNum;
			timeAvg /= studentNum;
		}
	}

}
