package com.anyview.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.github.pagehelper.PageInfo;

import java.util.List;

/**
 * 只留个total和list属性即可
 * 
 * @author pyc
 * @date 2020/11/24 22:22
 */
@JsonIgnoreProperties(value = {
		"endRow",
		"hasNextPage",
		"hasPreviousPage",
		"isFirstPage",
		"isLastPage",
		"navigateFirstPage",
		"navigateLastPage",
		"navigatePages",
		"navigatepageNums",
		"nextPage",
		"pageNum",
		"pageSize",
		"pages",
		"prePage",
		"size",
		"startRow"
})
public class AnyviewPageInfo<T> extends PageInfo<T> {

	public AnyviewPageInfo(List<T> list) {
		super(list);
	}

}
