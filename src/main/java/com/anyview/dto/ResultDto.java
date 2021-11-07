package com.anyview.dto;

import com.anyview.constants.ResultCodeEnum;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * @Author CZM pyc
 * @create 2020/10/23 14:05
 * 统一返回结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(value = {
		"successResult",
		"errorResult"
})
public class ResultDto<T> implements Cloneable {

	/**
	 * 自定义状态码
	 */
	private Integer code;

	/**
	 * 返回消息提示
	 */
	private String message;

	/**
	 * 泛型，返回消息实体类对象
	 */
	private T data;

	/**
	 * 是否为success
	 * @return
	 */
	public boolean isSuccessResult() {
		return Objects.equals(ResultCodeEnum.SUCCESS.getCode(), code);
	}

	/**
	 * 是否为error
	 * @return
	 */
	public boolean isErrorResult() {
		return !isSuccessResult();
	}

	/**
	 * 建造者模式1
	 * @param code
	 * @return
	 */
	public static <T> Builder<T> code(Integer code) {
		return new Builder<>(code);
	}

	/**
	 * 建造者模式 , 成功的情况
	 * @param <T>
	 * @return
	 */
	public static <T> Builder<T> success() {
		return code(ResultCodeEnum.SUCCESS.getCode());
	}

	/**
	 * 建造者模式 , 普通异常
	 * @param <T>
	 * @return
	 */
	public static <T> Builder<T> simpleError() {
		return code(ResultCodeEnum.CUSTOM_SIMPLE_ERROR_MESSAGE.getCode());
	}

	/**
	 * 建造者模式 , 重要异常(需要用户确定的那种)
	 * @param <T>
	 * @return
	 */
	public static <T> Builder<T> importantError() {
		return code(ResultCodeEnum.CUSTOM_IMPORTANT_ERROR_MESSAGE.getCode());
	}

	/**
	 * 按照enum进行创建ResultDto
	 * @param codeEnum 枚举
	 * @return
	 */
	public static <T> ResultDto<T> getErrorMessageByEnum(ResultCodeEnum codeEnum) {
		return new ResultDto<>(
				codeEnum.getCode(),
				codeEnum.getMessage(),
				null
		);
	}

	/**
	 * 请求成功，返回自定义code
	 * @param successCode
	 * @param data
	 * @param <T>
	 * @return
	 */
	public static <T> ResultDto<T> buildSuccessData(
			Integer successCode,
			T data
	) {
		return new ResultDto<T>(
				successCode,
				"",
				data
		);
	}

	/**
	 * 返回操作成功的相关信息
	 * @param message
	 * @return
	 */
	public static <T> ResultDto<T> buildSuccessMessage(String message) {
		return new ResultDto<>(
				ResultCodeEnum.SUCCESS.getCode(),
				message,
				null
		);
	}

	/**
	 * 返回操作成功的相关消息和数据
	 * @param message
	 * @param data
	 * @return
	 */
	public static <T> ResultDto<T> buildSuccessResult(
			String message,
			T data
	) {
		return new ResultDto<>(
				ResultCodeEnum.SUCCESS.getCode(),
				message,
				data
		);
	}

	/**
	 * 返回一个空的成功结果 , 通常用于{@link #isSuccessResult()}和{@link #isErrorResult()}的判断
	 * @return
	 */
	public static <T> ResultDto<T> buildSuccessResult() {
		return new ResultDto<>(
				ResultCodeEnum.SUCCESS.getCode(),
				null,
				null
		);
	}

	/**
	 * 返回操作成功的相关数据
	 * @param data
	 * @param <T>
	 * @return
	 */
	public static <T> ResultDto<T> buildSuccessData(T data) {
		return buildSuccessData(ResultCodeEnum.SUCCESS.getCode(), data);
	}

	/**
	 * 返回操作错误的相关信息
	 * @param errorCode 错误码
	 * @param message   错误信息
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public static <T> ResultDto<T> buildErrorMessage(
			Integer errorCode,
			String message
	) {
		return new ResultDto<>(
				errorCode,
				message,
				null
		);
	}

	/**
	 * 返回操作错误的相关信息
	 * @param message     错误信息
	 * @param isImportant 是否为重要信息
	 * @return
	 */
	public static <T> ResultDto<T> buildErrorMessage(
			String message,
			boolean isImportant
	) {
		return buildErrorMessage(isImportant ? ResultCodeEnum.CUSTOM_IMPORTANT_ERROR_MESSAGE.getCode() : ResultCodeEnum.CUSTOM_SIMPLE_ERROR_MESSAGE.getCode(), message);
	}

	/**
	 * 简单消息(需要前端简单提示几秒)
	 * @param message
	 * @return
	 */
	public static <T> ResultDto<T> buildSimpleErrorMessage(String message) {
		return buildErrorMessage(message, false);
	}

	/**
	 * 重要消息(需要前端用户确定)
	 * @param message
	 * @return
	 */
	public static <T> ResultDto<T> buildImportantErrorMessage(String message) {
		return buildErrorMessage(message, true);
	}

	/**
	 * 建造者模式
	 * @param <T>
	 */
	public static class Builder<T> {

		private final ResultDto<T> resultDto;

		public Builder(Integer code) {
			resultDto = new ResultDto<T>();
			resultDto.setCode(code);
		}

		public Builder<T> message(String message) {
			resultDto.setMessage(message);
			return this;
		}

		public Builder<T> data(T data) {
			resultDto.setData(data);
			return this;
		}

		public ResultDto<T> build() {
			return resultDto;
		}
	}

}
