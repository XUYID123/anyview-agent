package com.anyview.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 变量类型与可视化方法关联类
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class VisualRelationship implements AnyviewEntity {

	private static final long serialVersionUID = -5696114303769424896L;

	/** 关键字ID */
	private Long id;

	/** 变量类型 */
	private String type;

	/** 可视化数据域 */
	private String data;

	/** 可视化指针域 */
	private String pointer;

	/** 指针域长度名称 */
	private String sizeName;

	/** 关联的可视化方法(编号) */
	private String method;

	/** 关联的可视化方法名 */
	private String methodName;

	private String size_name;

}
