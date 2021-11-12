package com.anyview.scheme.handler;

import com.alibaba.excel.exception.ExcelAnalysisException;
import com.anyview.dto.ResultDto;
import com.anyview.scheme.exception.ImportantErrorException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局设置
 * 异常说明，io异常，先在抛出的地方捕获并进行日志打印，继续抛出，传到异常处理的地方，给用户一些有善提醒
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

	/**
	 * 全局异常处理
	 * @param t
	 * @return
	 */
	@ExceptionHandler({ImportantErrorException.class, ExcelAnalysisException.class})
	public ResultDto<?> handlerForImportantError(Throwable t) {
		t.printStackTrace();
		return ResultDto.buildImportantErrorMessage(t.getMessage());
	}




}
