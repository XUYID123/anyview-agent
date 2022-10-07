package com.anyview.exam.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-10-07 20:59
 **/
public class FanoutReceiver {

    private static final Logger log = LoggerFactory.getLogger(FanoutReceiver.class);

    @RabbitListener(queues = "#{queueForWebSocket.name}")
    public void receiver(List<String> clientsToReset) {
        log.info("队列接收到了主动断掉服务端 WebSocket 连接的消息: [{}]", clientsToReset);
        WebsocketServer.clearSome(clientsToReset);
    }

}
