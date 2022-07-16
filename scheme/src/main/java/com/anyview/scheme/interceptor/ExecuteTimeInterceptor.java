package com.anyview.scheme.interceptor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * @author pyc
 * @date 2020/12/5 16:41
 */
@Slf4j
public class ExecuteTimeInterceptor implements HandlerInterceptor {

	private static final String KEY = ExecuteTimeInterceptor.class + "executeTime";

	@Override
	public boolean preHandle(
			HttpServletRequest request,
			HttpServletResponse response,
			Object handler
	) throws Exception {
		request.setAttribute(KEY, System.currentTimeMillis());
		log.info("请求URL: {} , 处理器: {}", request.getRequestURL(), handler);
		return true;
	}

	@Override
	public void postHandle(
			HttpServletRequest request,
			HttpServletResponse response,
			Object handler,
			ModelAndView modelAndView
	) throws Exception {
		log.info("处理器: {} , 执行时间: {} ms", handler, System.currentTimeMillis() - (Long) request.getAttribute(KEY));
	}

}
