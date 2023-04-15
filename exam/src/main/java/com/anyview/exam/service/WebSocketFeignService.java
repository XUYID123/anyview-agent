package com.anyview.exam.service;

import com.anyview.dto.SocketMsg;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 使用openFeign调用websocket-service的接口
 * @author linjz
 */
@Component
@FeignClient(value = "websocket-service")
public interface WebSocketFeignService {
    /**
     * websocket模块对外提供的发送消息接口
     */
    @RequestMapping("/websocket/send")
    void sendMessage(SocketMsg<?> socketMsg);


    /**
     * 获取对应角色的连接数量
     * @param roleId 角色id
     * @return
     */
    @RequestMapping("/websocket/countuser")
    Integer countUser(Long roleId);

    /**
     * 获取所有角色连接数
     * @return 所有连接数
     */
    @RequestMapping("/websocket/count")
    Integer count();
}
