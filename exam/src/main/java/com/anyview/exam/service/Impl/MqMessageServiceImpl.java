package com.anyview.exam.service.Impl;

import com.anyview.exam.constants.RabbitMqConstants;
import com.anyview.exam.service.MqMessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.util.Date;

/**
 * 基于rabbit mq的业务处理类，包括向队列发布消息以及接受消息
 * @author Makonike
 * @date 2022-02-12 12:37
 **/
@Slf4j
@Service
public class MqMessageServiceImpl implements MqMessageService {

    @Resource
    private RabbitTemplate rabbitTemplate;

    /**
     * 指定交换机路由发送消息
     * @param exchange      交换机
     * @param routingKey    路由键
     * @param message       信息
     */
    @Override
    public void sendMessage(String exchange, String routingKey, Object message) {
        rabbitTemplate.convertAndSend(exchange, routingKey, message);
        log.info("'指定路由发送信息' time:{},exchange:{},routing-key:{},消息:{}",
                new Date(), exchange, routingKey, message);
    }

    /**
     * 发送广播信息
     * @param msg 信息
     */
    @Override
    public void sendFanoutMessage(Object msg){
        rabbitTemplate.convertAndSend(RabbitMqConstants.FANOUT_EXCHANGE_NAME, "", msg);
        log.info("'发送广播信息' time:{},消息:{}", new Date(), msg);
    }

    /**
     * 发送延迟信息
     * @param ttl 延迟时间(ms)
     * @param msg 信息
     */
    @Override
    public void sendMessageWithExpireTime(String exchange, String routingKey, Integer ttl, Object msg) {
        rabbitTemplate.convertAndSend(exchange, routingKey,
                msg, message -> {
                    message.getMessageProperties().setDelay(ttl);
                    return message;
                });
        log.info("'发送延迟信息' time:{},exchange:{},routing-key:{},ttl:{},消息:{}",
                new Date(), exchange, routingKey, ttl, msg);
    }
}
