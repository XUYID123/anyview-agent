package com.anyview.test.interceptor;

import com.anyview.test.utils.TestApplicationHelper;
import com.anyview.utils.JwtUtil;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * @author pyc
 * @date 2020/11/22 13:07
 */
public class UseInfoInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws Exception {
        String token = request.getHeader("token");
        // 考虑到可能存在无token的情况
        if (token != null && !token.isEmpty()) {
            TestApplicationHelper.setCurrentUserInfo(JwtUtil.getCurrentUser(token));
        }
        return true;
    }

    @Override
    public void postHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            ModelAndView modelAndView
    ) throws Exception {
        TestApplicationHelper.removeCurrentUserInfo();
    }
}
