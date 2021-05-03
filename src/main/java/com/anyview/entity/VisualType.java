package com.anyview.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/***
 * 可视化类型
 *
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class VisualType implements AnyviewEntity {

	private static final long serialVersionUID = 7704948841562867813L;
	 /* 作用：
    1. 关于ID列的说明：
（1）首2位指示数据结构的类型。其中：
      01：集合
      02：线性结构
      03：链表
      04：栈
      05：队列
      06：哈希表
      07：广义表
      08：树
      09：图
      10：排序
 （2）后4位用于指示同一类数据结构的不同可视化方法

2. “名称”列用于显示在学生端前端，指示可用于某变量的可视化方法。

3. 在布局方式列中，值”1“表示水平布局；值”2“表示垂直布局

   */
	/** 可视化类型表ID */
	private String id;

	/** 可视化类型名称 */
	private String name;

	/** 布局方式“1”表示水平布局；“2”表示垂直布局 */
	private Integer layout;

	/** 备注 */
	private String comment;

}
