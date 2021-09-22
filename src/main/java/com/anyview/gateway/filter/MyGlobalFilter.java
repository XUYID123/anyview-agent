package com.anyview.gateway.filter;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.UserInfo;
import com.anyview.gateway.config.ReleasePathConfig;
import com.anyview.gateway.exception.InvalidException;
import com.anyview.gateway.exception.ValidatorException;
import com.anyview.gateway.service.AccessControlService;
import com.anyview.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;

import org.springframework.core.Ordered;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;

/**
 * @Author CZM
 * @create 2020/10/13 16:45
 */
@Slf4j
@Component
public class MyGlobalFilter implements GlobalFilter, Ordered {

    @Autowired
    AccessControlService accessControlService;

    @Autowired
    ReleasePathConfig releasePathConfig;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().toString();
        List<String> endWith = releasePathConfig.getEndWith();
        for (String endPath : endWith) {
            if (path.endsWith(endPath)) {
                //放行
                return chain.filter(exchange);
            }
        }
        /**
         * /+exam-service+/+exam+/+list = 6 或
         *  /+exam-service+/+exam+/+list+/ = 7  进行验证
         */
        List<PathContainer.Element> elements = request.getPath().elements();
        if (elements.size() >= 6) {
            //websocket连接放行
            if ("websocket".equals(elements.get(3).value())) {
                String token = elements.get(5).value();
                if(StringUtils.isBlank(token) || Objects.isNull(JwtUtil.getCurrentUser(token))){
                    //websocket连接无token或者token失效
                    throw new InvalidException(ResultCodeEnum.INVALID_WEBSOCKET_CONNECTION.getMessage());
                }
                return chain.filter(exchange);
            }
            UserInfo user = null;
            List<String> tokens = request.getHeaders().get("token");
            if (!CollectionUtils.isEmpty(tokens) && !"".equals(tokens.get(0))) {
                Claims body = JwtUtil.getBody(tokens.get(0));
                user = JwtUtil.getCurrentUser(body);
                if(user.isStudent()){
                    if(!accessControlService.isCurrentUser(user, tokens.get(0))) {
                        //当前旧token的用户已经再次登陆，此token失效
                        throw new InvalidException(ResultCodeEnum.IDENTITY_INVALID.getMessage());
                    }
                }

            } else {
                throw new ValidatorException(ResultCodeEnum.NOT_TOKEN_REQUEST.getMessage());
            }
            //验证权限
            if (accessControlService.hadAccess(user.getRoleId(), getAccessPath(elements))) {
                //放行
                return chain.filter(exchange);
            } else {
                throw new ValidatorException("用户：" + user.getName() + "的权限不足！无法访问：" + path);
            }
        } else {
            //放行
            return chain.filter(exchange);
        }

    }

    /**
     * 获取权限校验路径
     *
     * @param elements
     * @return
     */
    private String getAccessPath(List<PathContainer.Element> elements) {
        return "/" + elements.get(3).value() + "/" + elements.get(5).value();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
