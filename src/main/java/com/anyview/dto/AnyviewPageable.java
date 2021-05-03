package com.anyview.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 分页的东西 , 包装了这些参数
 */
@Data
@NoArgsConstructor
public class AnyviewPageable {

	/**
	 * 页码
	 */
	private Integer pageNumber;

	/**
	 * 页面大小
	 */
	private Integer pageSize;

	/**
	 * 其他参数
	 */
	private Map<String, Object> params;


	/**
	 * 构造器1
	 * @param pageNumber
	 * @param pageSize
	 */
	public AnyviewPageable(
			Integer pageNumber,
			Integer pageSize
	) {
		this(pageNumber, pageSize, new HashMap<>());
	}

	/**
	 * 构造器2
	 * @param pageNumber
	 * @param pageSize
	 * @param params
	 */
	public AnyviewPageable(
			Integer pageNumber,
			Integer pageSize,
			Map<String, Object> params
	) {
		this.pageNumber = pageNumber;
		this.pageSize = pageSize;
		this.params = Objects.requireNonNull(params);
		if (isPageable()) {
			check();
		}
	}

	/**
	 * 构造器3 , 要求不分页的情况下使用
	 * @param params
	 */
	public AnyviewPageable(Map<String, Object> params) {
		this(null, null, params);
	}

	/**
	 * 是否可分页
	 * @return
	 */
	public boolean isPageable() {
		return pageNumber != null && pageSize != null;
	}

	/**
	 * 分页参数检查
	 */
	private void check() {
		if (pageNumber < 1 || pageSize <= 0) {
			throw new RuntimeException("要求页码 >= 1, 并且页面大小 > 0");
		}
	}

	public void put(
			String param,
			Object value
	) {
		params.put(param, value);
	}
}
