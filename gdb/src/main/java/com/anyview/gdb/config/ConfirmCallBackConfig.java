package com.anyview.gdb.config;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

/**
 * 发布确认配置
 * @author Makonike
 * @date 2022-02-12 0:04
 **/
@Slf4j
@Component
public class ConfirmCallBackConfig implements RabbitTemplate.ConfirmCallback, RabbitTemplate.ReturnCallback {

    @Resource
    RabbitTemplate rabbitTemplate;

    /**
     * 因为ConfirmCallback是内部类，因此需要往对象中注入该对象
     */
    @PostConstruct
    public void init(){
        rabbitTemplate.setConfirmCallback(this);
        rabbitTemplate.setReturnCallback(this);
        rabbitTemplate.setMessageConverter(new Jackson2JsonMessageConverter());
    }

    /**
     * 交换机确认回调接口
     * @param correlationData 回调消息的id和有关数据，由生产者填写
     * @param ack 如果交换机接收到消息:true else false
     * @param cause 成功: null 失败: 原因
     */
    @Override
    public void confirm(CorrelationData correlationData, boolean ack, String cause) {
        String id = correlationData != null ? correlationData.getId() : "";
        if(ack){
            // 消息接受成功
            log.info("交换机接受消息:'{}'成功！", id);
        } else {
            // 消息接受失败
            // TODO: 存储信息等待下次发送
            log.info("交换机接受消息:'{}'失败！原因是:'{}'", id, cause);
        }
    }

    /**
     * 回退信息，只有不可路由的消息才能回退
     * @param message       回退信息
     * @param replyCode     回复代码
     * @param replyText     回复文本
     * @param exchange      交换机
     * @param routingKey    路由键
     */
    @Override
    public void returnedMessage(@NonNull Message message,
                                int replyCode,
                                @NonNull String replyText,
                                @NonNull String exchange,
                                @NonNull String routingKey) {
        log.info("交换机消息'{}'回退生产者, 原因是:'{}'", new String(message.getBody()), replyText);
    }
}
