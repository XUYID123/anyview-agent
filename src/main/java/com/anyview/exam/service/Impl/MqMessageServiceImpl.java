package com.anyview.exam.service.Impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.parser.Feature;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.exam.constants.RabbitMqConstants;
import com.anyview.exam.service.MqMessageService;
import com.anyview.exam.task.NotifyTask;
import com.anyview.exam.websocket.WebsocketServer;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.IOException;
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

    @Resource
    private NotifyTask notifyTask;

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

    /**
     * 向默认延迟信道的发送延迟消息
     * @param ttl 延迟时间(ms)
     * @param msg 信息
     */
    @Override
    public void sendMessageWithExpireTimeToDelayExchange(String routingKey, Integer ttl, Object msg) {
        sendMessageWithExpireTime(RabbitMqConstants.DELAYED_EXCHANGE_NAME,
                routingKey, ttl, msg);
    }

    /**
     * 根据检测学生在线状态的路由键向延迟信道发送消息
     * @param ttl   延迟时间(ms)
     * @param msg   延迟信息
     */
    @Override
    public void sendMessageToDelayExchangeForOnlineTimeCheck(Integer ttl, Object msg) {
        sendMessageWithExpireTimeToDelayExchange(RabbitMqConstants.DELAYED_ROUTING_KEY_FOR_ONLINE_TIME_CHECK, ttl, msg);
    }

    /**
     * 根据更改练习状态的路由键向延迟信道发送消息
     * @param ttl   延迟时间(ms)
     * @param msg   延迟信息
     */
    @Override
    public void sendMessageToDelayExchangeForPractice(Integer ttl, Object msg) {
        sendMessageWithExpireTimeToDelayExchange(RabbitMqConstants.DELAYED_ROUTING_KEY_FOR_PRACTICE, ttl, msg);
    }

    /**
     * 默认延迟队列消费者
     * @param message 信息
     * @param channel 信道
     */
    @Override
    @RabbitListener(queues = {RabbitMqConstants.DELAYED_QUEUE_NAME})
    public void delayedMsgReceiver(Message message, Channel channel) {
        final long deliveryTag = message.getMessageProperties().getDeliveryTag();
        log.info("'收到延迟信息' now:'{}',receive msg:'{}',conn:'{}'", new Date(), new String(message.getBody()), channel.getConnection());
        try {
            channel.basicAck(deliveryTag, false);
            // DONE: service code
            if(RabbitMqConstants.DELAYED_ROUTING_KEY_FOR_ONLINE_TIME_CHECK.equals(message.getMessageProperties().getReceivedRoutingKey())){
                notifyTask.notifyOnlineTokenCheck(new String(message.getBody()));
            } else if(RabbitMqConstants.DELAYED_ROUTING_KEY_FOR_PRACTICE.equals(message.getMessageProperties().getReceivedRoutingKey())){
                notifyTask.notifyPracticeStatusFinish(new String(message.getBody()));
            }
        } catch (IOException e) {
            log.error("消息接受'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
            try {
                channel.basicReject(deliveryTag, true);
            } catch (IOException ex) {
                log.error("拒绝消息失败'{}'", deliveryTag);
            }
        } catch (Exception e){
            log.error("消息处理'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
            e.printStackTrace();
        }
    }

    /**
     * 广播队列监听器，用于传递信息
     * @param message 信息
     * @param channel 信道
     */
    @Override
    @RabbitListener(queues = {"#{queueConfig.FANOUT_QUEUE_NAME}"})
    public void fanoutMsgReceiver(Message message, Channel channel) {
        final long deliveryTag = message.getMessageProperties().getDeliveryTag();
        log.info("'收到广播信息' now:'{}',receive msg:'{}',conn:'{}'", new Date(), new String(message.getBody()), channel.getConnection());
        try {
            channel.basicAck(deliveryTag, false);
            // DONE: service code
            Object parse = JSON.parse(message.getBody());
            String messageBody = parse.toString();
            ExamRedisMsg<?> examRedisMsg = JSON.parseObject(messageBody,ExamRedisMsg.class, Feature.OrderedField);
            WebsocketServer.sendObjectMessage(examRedisMsg.getContent(), examRedisMsg.getRoleId(), examRedisMsg.getUserId());
        } catch (IOException e) {
            log.error("消息接受'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
            try {
                channel.basicReject(deliveryTag, true);
            } catch (IOException ex) {
                log.error("拒绝消息失败'{}'", deliveryTag);
            }
        } catch (Exception e){
            log.error("消息处理'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
            e.printStackTrace();
        }

    }

    /**
     * 直接队列监听器，用于监听做题通过的处理通知
     * @param message 信息
     * @param channel 信道
     */
    @Override
    @RabbitListener(queues = {RabbitMqConstants.DIRECT_QUESTION_QUEUE})
    public void questionPassReceiver(Message message, Channel channel) {
        final long deliveryTag = message.getMessageProperties().getDeliveryTag();
        log.info("'收到广播信息' now:'{}',receive msg:'{}',conn:'{}'", new Date(), new String(message.getBody()), channel.getConnection());
        try {
            channel.basicAck(deliveryTag, false);
            // DONE: service code
            notifyTask.questionPassHandler(new String(message.getBody()));
        } catch (IOException e) {
            log.error("消息接受'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
            try {
                channel.basicReject(deliveryTag, true);
            } catch (IOException ex) {
                log.error("拒绝消息失败'{}'", deliveryTag);
            }
        } catch (Exception e){
            log.error("消息处理'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
        }
    }
}
