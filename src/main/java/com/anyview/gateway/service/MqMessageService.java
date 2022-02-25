package com.anyview.gateway.service;

/**
 * RabbitMq 处理工具类
 * @author Makonike
 * @date 2022-02-25 21:56
 **/
public interface MqMessageService {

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
}
