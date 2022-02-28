package com.anyview.exam.service;

import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;

/**
 * 基于rabbit mq的业务处理类，包括向队列发布消息以及接受消息
 * @author Makonike
 * @date 2022-02-12 0:54
 **/
public interface MqMessageService {

    /**
     * 发送信息
     * @param exchange      交换机
     * @param routingKey    路由键
     * @param message       信息
     */
    void sendMessage(String exchange, String routingKey, Object message);

    /**
     * 发送广播信息
     * @param msg 信息
     */
    void sendFanoutMessage(Object msg);

    /**
     * 发送延迟消息
     * @param exchange   交换机名
     * @param routingKey 路由键
     * @param ttl        延迟时间(ms)
     * @param msg        信息
     */
    void sendMessageWithExpireTime(String exchange, String routingKey, Integer ttl, Object msg);

    /**
     * 向默认延迟信道发送延迟消息
     * @param routingKey 路由键
     * @param ttl 延迟时间(ms)
     * @param msg 信息
     */
    void sendMessageWithExpireTimeToDelayExchange(String routingKey, Integer ttl, Object msg);

    /**
     * 根据检测学生在线状态的路由键向延迟信道发送消息
     * @param ttl   延迟时间(ms)
     * @param msg   延迟信息
     */
    void sendMessageToDelayExchangeForOnlineTimeCheck(Integer ttl, Object msg);

    /**
     * 根据更改练习状态的路由键向延迟信道发送消息
     * @param ttl   延迟时间(ms)
     * @param msg   延迟信息
     */
    void sendMessageToDelayExchangeForPractice(Integer ttl, Object msg);

    /**
     * 延迟队列消费者
     * @param message 信息
     * @param channel 信道
     */
    void delayedMsgReceiver(Message message, Channel channel);

    /**
     * 广播队列监听器，用于传递信息
     * @param message 信息
     * @param channel 信道
     */
    void fanoutMsgReceiver(Message message, Channel channel);

    /**
     * 直接队列监听器，用于监听做题通过的处理通知
     * @param message 信息
     * @param channel 信道
     */
    void questionPassReceiver(Message message, Channel channel);
}
