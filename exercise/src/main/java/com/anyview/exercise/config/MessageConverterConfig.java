package com.anyview.exercise.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ErrorHandler;

/**消费者消息反序列化加单独的rabbitmq连接池
 * @author dyr
 * @data 2022/3/8
 * @apiNote
 */

@Configuration
public class MessageConverterConfig {


    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(CachingConnectionFactory cachingConnectionFactory
                                                                               ) {

        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        // 连接工厂
        factory.setConnectionFactory(cachingConnectionFactory);
        // 消息格式转换
        factory.setMessageConverter(new Jackson2JsonMessageConverter());
        // 消费者消息确认模式
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        // 并发数
        factory.setConcurrentConsumers(5);
        factory.setMaxConcurrentConsumers(10);
        // 预取数
        factory.setPrefetchCount(100);
        factory.setChannelTransacted(false);
        factory.setBatchSize(20);
        factory.setDefaultRequeueRejected(false);
        return factory;
    }
}
