package com.anyview.entity;


import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * Entity - 学生与班级对应信息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClassAndStudent implements AnyviewEntity {

	private static final long serialVersionUID = -956779831817255459L;

	/** ID */
	private Long id;

	/** 学生班级ID */
	private Long cid;

	/** 学生ID */
	private Long sid;

}
