package com.anyview.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 作业表内容(作业表-题目关系表)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SchemeContentTable implements AnyviewEntity {
	/** 作业内容表id */
	private Long id;

	/** 作业表id */
	private Long vid;

	/** 题目id */
	private Long pid;

	/** 状态 */
	private Integer status;

	/** 分值 */
	private Float score;

	/** 开始时间 */
	private Date startTime;

	/** 结束时间 */
	private Date finishTime;

	/** 是否删除 */
	private Boolean enabled = true;

	private String questionBankName;

    //对应上question，方便获取question的一些信息
	private Question question;

}
