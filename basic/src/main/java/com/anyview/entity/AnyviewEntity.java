package com.anyview.entity;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.UserInfo;
import com.anyview.utils.AnyviewEntitySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.io.Serializable;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 实体基类
 * @author pyc
 */
@JsonIgnoreProperties(value = {
		"enabled",
		"idOfCreatedBy",
		"roleIdOfCreatedBy",
		"idOfUpdatedBy",
		"roleIdOfUpdatedBy"
})
public interface AnyviewEntity extends Serializable {

	/**
	 * 设置最新的更新者/更新日期信息 , 如果是新增的,则设置创建者/创建日期
	 * @throws Exception
	 * @see {@link CurrentUserInfo#get()}
	 */
	default void setNewestInfo() {
		AnyviewEntitySetter.setNewestInfo(this);
	}

}
