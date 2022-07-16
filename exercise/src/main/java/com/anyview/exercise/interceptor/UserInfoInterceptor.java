package com.anyview.exercise.interceptor;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.utils.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Objects;

/**
 * @author xql
 * @date 2021.5.5
 */
@Slf4j
public class UserInfoInterceptor implements HandlerInterceptor {

    /**
     * 拦截没有token
     * @param request
     * @param response
     * @param handler
     * @return
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        log.info(request.getRequestURI());
        String token = request.getHeader("token");
        // 考虑到可能存在无token的情况
        if (!Objects.isNull(token) && !token.isEmpty()) {
            // 存入用户线程
            UserInfo currentUser = JwtUtil.getCurrentUser(token);
            log.info("roleId: {}; id: {}", currentUser.getRoleId(), currentUser.getId());
            CurrentUserInfo.set(currentUser);
        }
        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) throws Exception {
        CurrentUserInfo.remove();
    }
}
