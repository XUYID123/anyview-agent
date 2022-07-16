package com.anyview.gateway.filter;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.UserInfo;
import com.anyview.gateway.config.ReleasePathConfig;
import com.anyview.gateway.constant.NumberConstant;
import com.anyview.gateway.constant.StringConstant;
import com.anyview.gateway.exception.InvalidException;
import com.anyview.gateway.exception.ValidatorException;
import com.anyview.gateway.service.AccessControlService;
import com.anyview.gateway.service.MqMessageService;
import com.anyview.gateway.util.RedisUtil;
import com.anyview.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * @Author CZM
 * @create 2020/10/13 16:45
 */
@Slf4j
@Component
public class MyGlobalFilter implements GlobalFilter, Ordered {

    @Resource
    AccessControlService accessControlService;

    @Resource
    ReleasePathConfig releasePathConfig;

    @Resource
    private RedisUtil redisUtil;

    @Resource
    private MqMessageService mqMessageService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().toString();

        //放行无需鉴权的路径（注意仅仅限于结尾的equal，可做后续拓展）
        List<String> endWith = releasePathConfig.getEndWith();
        //放行以XXX开头的路径
        List<String> startWith = releasePathConfig.getStartWith();
        for (String endPath : endWith) {
            if (path.endsWith(endPath)) {
                //放行
                return chain.filter(exchange);
            }
        }
        for (String startPath : startWith) {
            if (path.startsWith(startPath)) {
                //放行
                return chain.filter(exchange);
            }
        }

        //比如“/user-service/user/login”可以拆分成elements的value依次为：“/”、“user-service”、“/”、“user”、“/”、“login”
        List<PathContainer.Element> elements = request.getPath().elements();
        //比如大于等于4（去除服务名）才是有效路径
        if (elements.size() >= NumberConstant.INT_FOUR) {
            //如果是websocket请求暂时直接放行
            if (StringConstant.STRING_WEBSOCKET.equals(elements.get(NumberConstant.INT_THREE).value())) {
                String token = elements.get(5).value();
                if (StringUtils.isBlank(token) || Objects.isNull(JwtUtil.getCurrentUser(token))) {
                    //websocket连接无token或者token失效
                    throw new InvalidException(ResultCodeEnum.INVALID_WEBSOCKET_CONNECTION.getMessage());
                }
                return chain.filter(exchange);
            }

            UserInfo user;
            //获取请求头的token
            List<String> tokens = request.getHeaders().get(StringConstant.STRING_TOKEN);
            if (tokens == null || tokens.size() == 0) {
                //请求头没有token
                throw new InvalidException(ResultCodeEnum.NOT_TOKEN_REQUEST.getMessage());
            }
            Claims body = JwtUtil.getBody(tokens.get(0));
            user = JwtUtil.getCurrentUser(body);
            if (user.isStudent() && !accessControlService.isCurrentUser(user, JwtUtil.getIssuedAt(body).getTime())) {
                //当前旧token的用户已经再次登陆，此token失效
                log.warn("用户:'{}',角色:'{}',token失效'{}'", user.getId(), user.getRoleId(), request.getPath());
                throw new InvalidException(ResultCodeEnum.IDENTITY_INVALID.getMessage());
            }
            //进行具体到接口的鉴权
            if (accessControlService.hadApiAccess(user.getRoleId(), getAccessPath(elements))
                    || accessControlService.hadAccess(user.getRoleId(), getAccessPath(elements))) {
                // 放行
                // 刷新一下可滞留时间(重新存储延迟事件、并向延迟队列发送定时提醒消息)
                if (user.isStudent()) {
                    if (!redisUtil.zSetRemove(StringConstant.Z_SET_KEY_FOR_ONLINE_TIME_CHECK, user.getId() + ";" + user.getRoleId())) {
                        redisUtil.zSet(StringConstant.Z_SET_KEY_FOR_ONLINE_TIME_CHECK, user.getId() + ";" + user.getRoleId(), System.currentTimeMillis() + StringConstant.TOKEN_LIVE_TIME);
                        mqMessageService.sendMessageToDelayExchangeForOnlineTimeCheck(StringConstant.TOKEN_LIVE_TIME, user.getRoleId() + "_" + user.getId());
                    }
                }
                log.info("用户:'{}',角色:'{}',访问接口放行'{}'", user.getId(), user.getRoleId(), request.getPath());
                return chain.filter(exchange);
            } else {
                log.warn("用户:'{}',角色:'{}',访问接口权限不足'{}'", user.getId(), user.getRoleId(), request.getPath());
                throw new ValidatorException("用户：" + user.getName() + "的权限不足！无法访问：" + path);
            }
        }

        //这不是一个正确的路径（只包括了服务名）
        throw new ValidatorException("错误的路径");
    }

    /**
     * 获取权限校验路径
     *
     * @param elements 比如“/user-service/user/login”可以拆分成elements的value依次为：“/”、“user-service”、“/”、“user”、“/”、“login”
     * @return 返回鉴权路径（其实就是用于和redis中的权限路径比较的路径）
     */
    private String getAccessPath(List<PathContainer.Element> elements) {
        StringBuilder path = new StringBuilder();
        //只需要拼接基数（不需要服务名，即去除1，从index=3开始）的value即可
        for (int index = NumberConstant.INT_THREE; index < elements.size(); index = index + NumberConstant.INT_TWO) {
            path.append("/").append(elements.get(index).value());
        }
        return path.toString();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
