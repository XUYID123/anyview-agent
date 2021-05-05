package com.anyview.scheme.handler;

import com.anyview.dto.ResultDto;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局设置
 * @author pyc
 * @date 2020/10/30 13:49
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	/**
	 * 全局异常处理
	 * @param t
	 * @return
	 */
	@ExceptionHandler(Throwable.class)
	public ResultDto<?> handler(Throwable t) {
		t.printStackTrace();
		return ResultDto.buildSimpleErrorMessage(t.getMessage());
	}

}
