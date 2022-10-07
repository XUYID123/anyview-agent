package com.anyview.gateway.server;

import com.anyview.constants.HashRingConstant;
import com.anyview.utils.JsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Redis订阅频道广播发送者
 * @author Makonike
 * @date 2022-10-05 21:04
 **/
@Component
public class FanoutSender {

    private static final Logger log = LoggerFactory.getLogger(FanoutSender.class);

    private final RabbitTemplate rabbitTemplate;

    public FanoutSender(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void send(List<String> clientsToReset) {
        log.info("开始向所有 WebSocket 实例发送广播: [{}]", JsonUtil.toJson(clientsToReset));
        rabbitTemplate.convertAndSend(HashRingConstant.FANOUT_EXCHANGE_NAME, "", clientsToReset);
    }

}
