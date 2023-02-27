package com.anyview.exercise.service;

import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;

import java.util.Map;

/**
 * 消息对列处理接口
 * @author dyr
 * @data 2022/3/8
 * @apiNote
 */
public interface RabbitMqMessageService {

       void  incrementalDetectionConsumer(Map map, Channel channel, Message message);

       /**
        * 复杂度计算队列消费者
        * @param map
        * @param channel
        * @param message
        */
       void  codeComplexityCalculationConsumer(Map map, Channel channel, Message message);
}
