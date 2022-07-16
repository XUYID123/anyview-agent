package com.anyview.entity;


import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author builder
 */
@Data
@NoArgsConstructor
public class SystemCourse implements AnyviewEntity {

    /** 知识点集合id */
	private Long id;
    /** 知识点集合名称（课程名）*/
	private String name;
	/** 知识点集合下的所有章 */
	private List<Chapter> chapterList;
}
