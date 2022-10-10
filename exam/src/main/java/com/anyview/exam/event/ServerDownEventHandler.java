package com.anyview.exam.event;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.HashRingConstant;
import com.anyview.constants.MessageTypeEnum;
import com.anyview.exam.websocket.WebsocketServer;
import com.anyview.hashring.WebSocketMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 监听服务下线的处理器
 * @author Makonike
 * @date 2022-10-07 20:49
 **/
@Component
public class ServerDownEventHandler implements ApplicationListener<ContextClosedEvent> {

    private static final Logger logger = LoggerFactory.getLogger(ServerDownEventHandler.class);

    final StringRedisTemplate stringRedisTemplate;

    public ServerDownEventHandler(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public void onApplicationEvent(ContextClosedEvent contextClosedEvent) {
        logger.debug("当前 WebSocket 实例 - 准备下线 {}", contextClosedEvent.getApplicationContext().getDisplayName());
        logger.info("Redis 发布服务下线消息，通知网关移除相关节点");
        stringRedisTemplate.convertAndSend(HashRingConstant.REDIS_TOPIC_CHANNEL,
                JSON.toJSONString(WebSocketMessage.toUserOrServerMessage(
                        MessageTypeEnum.FOR_SERVER, HashRingConstant.SERVER_DOWN_MESSAGE, WebsocketServer.count()))
        );
        logger.info("服务实例开始主动断开所有 WebSocket 连接...");
        WebsocketServer.clearAll();
    }
}
