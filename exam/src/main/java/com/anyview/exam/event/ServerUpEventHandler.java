package com.anyview.exam.event;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.HashRingConstant;
import com.anyview.constants.MessageTypeEnum;
import com.anyview.exam.websocket.WebsocketServer;
import com.anyview.hashring.WebSocketMessage;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 监听服务启动的处理器
 * @author Makonike
 * @date 2022-10-07 20:40
 **/
@Component
public class ServerUpEventHandler implements ApplicationListener<ApplicationReadyEvent> {

    private static final Logger logger = LoggerFactory.getLogger(ServerUpEventHandler.class);

    final StringRedisTemplate stringRedisTemplate;

    public ServerUpEventHandler(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public void onApplicationEvent(@NotNull ApplicationReadyEvent applicationReadyEvent) {
        logger.debug("当前 WebSocket 实例 - 准备就绪，即将发布上线消息. {}", applicationReadyEvent);
        try {
            // Sleep 是为了确保该实例 100% 准备好了
            Thread.sleep(5000);
        } catch (InterruptedException ignore) {
            Thread.currentThread().interrupt();
        }
        logger.info("WebSocket 实例通过 Redis 发布服务上线消息：通知网关更新哈希环");
        // 这里消息内容复用面向客户端的实体类
        stringRedisTemplate.convertAndSend(HashRingConstant.REDIS_TOPIC_CHANNEL,
                JSON.toJSONString(WebSocketMessage.toUserOrServerMessage(
                        MessageTypeEnum.FOR_SERVER, HashRingConstant.SERVER_UP_MESSAGE, WebsocketServer.count()))
        );
    }
}
