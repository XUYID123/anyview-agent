package com.anyview.entity;


import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SystemModule implements AnyviewEntity {

	/** id主键 */
	private Long id;

	/** 用来给前端路由的 */
	private String index;

	/** 模块名称 */
	private String name;

	/** 排序(虽然没什么用) */
	private Integer sort;

}
