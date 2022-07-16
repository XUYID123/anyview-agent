package com.anyview.gateway.service.impl;

import com.anyview.gateway.constant.StringConstant;
import com.anyview.gateway.service.MqMessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 基于rabbit mq的业务处理类，包括向队列发布消息以及接受消息
 * @author Makonike
 * @date 2022-02-25 21:56
 **/
@Slf4j
@Service
public class MqMessageServiceImpl implements MqMessageService {

    @Resource
    private RabbitTemplate rabbitTemplate;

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

    /**
     * 向默认延迟信道的发送延迟消息
     * @param ttl 延迟时间(ms)
     * @param msg 信息
     */
    @Override
    public void sendMessageWithExpireTimeToDelayExchange(String routingKey, Integer ttl, Object msg) {
        sendMessageWithExpireTime(StringConstant.DELAYED_EXCHANGE_NAME,
                routingKey, ttl, msg);
    }

    /**
     * 根据检测学生在线状态的路由键向延迟信道发送消息
     * @param ttl   延迟时间(ms)
     * @param msg   延迟信息
     */
    @Override
    public void sendMessageToDelayExchangeForOnlineTimeCheck(Integer ttl, Object msg) {
        sendMessageWithExpireTimeToDelayExchange(StringConstant.DELAYED_ROUTING_KEY_FOR_ONLINE_TIME_CHECK, ttl, msg);
    }

}
