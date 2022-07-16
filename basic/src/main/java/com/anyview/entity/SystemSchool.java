package com.anyview.entity;


import cn.afterturn.easypoi.excel.annotation.Excel;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SystemSchool implements AnyviewEntity {
	/** 学校系统表ID */
	private Long id;

	/** 学校名称 */
	@Excel(name = "学校")
	private String name;

	/** 标识码 */
	@Excel(name = "标识码", orderNum = "1")
	private String code;

	/** 主管部门 */
	@Excel(name = "主管部门", orderNum = "2")
	private String dept;

	/** 省份 */
	@Excel(name = "所在地", orderNum = "3")
	private String address;

	/** 办学层次 */
	@Excel(name = "办学层次", orderNum = "4")
	private String level;

	/** 备注 */
	@Excel(name = "备注", orderNum = "5")
	private String remark;

	/** 是否在Anyview这边进行注册(也就是添加到学校表) */
	private Boolean isRegistered;

}
