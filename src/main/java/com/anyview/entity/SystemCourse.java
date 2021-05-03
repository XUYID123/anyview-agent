package com.anyview.entity;


import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SystemCourse implements AnyviewEntity {
    /** 知识点集合id */
	private Long id;
    /** 知识点集合名称（课程名）*/
	private String name;

}
