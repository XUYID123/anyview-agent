package com.anyview.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.text.SimpleDateFormat;

/**
 * @author pyc
 * @date 2020/11/29 20:25
 */
public abstract class JsonUtil {

	/**
	 * user模块的日期格式化
	 */
	private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

	/**
	 * 使用jackson
	 */
	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().setDateFormat(DATE_FORMAT);

	/**
	 * 将obj转为其他类
	 * <p>
	 * example: {@link com.anyview.dto.UserInfo} <-> {@link com.anyview.dto.User}
	 * </p>
	 * 
	 * @param obj 对象
	 * @param <T> 希望返回的对象的类型
	 * @return
	 */
	public static <T> T cast(Object obj) {
		return parseJson(toJson(obj));
	}

	/**
	 * 解析json字符串
	 * 
	 * @param text json字符串
	 * @param <T>  希望返回的对象的类型
	 * @return
	 * @throws JsonProcessingException
	 */
	public static <T> T parseJson(String text) {
		try {
			return OBJECT_MAPPER.readValue(text, new TypeReference<T>() {
			});
		} catch (JsonProcessingException e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
	}

	/**
	 * 转成json字符串
	 * 
	 * @param obj
	 * @return
	 * @throws JsonProcessingException
	 */
	public static String toJson(Object obj) {
		try {
			return OBJECT_MAPPER.writeValueAsString(obj);
		} catch (JsonProcessingException e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
	}

}
