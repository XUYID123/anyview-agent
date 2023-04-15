package com.anyview.exam.config;

import com.anyview.exam.constants.RabbitMqConstants;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ErrorHandler;

/**
 * 队列配置类，主要是交换机、队列的声明
 * @author Makonike
 * @date 2022-02-11 23:55
 **/
@Configuration(value = "queueConfig")
public class QueueConfig {

    public static final String FANOUT_QUEUE_NAME = RabbitMqConstants.FANOUT_QUEUE_NAME + RabbitMqConstants.FANOUT_APP_ID;

    /**
     * 用于通信的广播队列
     * @return 广播队列
     */
    @Bean("fanoutQueue")
    public Queue fanoutQueue(){
        return new Queue(FANOUT_QUEUE_NAME, true, false, true);
    }

    /**
     * 用于答题通过通知的直接队列
     * @return 直接队列
     */
    @Bean("directQueue")
    public Queue directQueue(){
        return new Queue(RabbitMqConstants.DIRECT_QUESTION_QUEUE, true, false, false);
    }

    /**
     * 广播交换机
     * @return topicExchange
     */
    @Bean("fanoutExchange")
    public FanoutExchange fanoutExchange(){
        ExchangeBuilder exchangeBuilder = ExchangeBuilder.fanoutExchange(RabbitMqConstants.FANOUT_EXCHANGE_NAME);
        // 可持久化
        exchangeBuilder.durable(true);
        return exchangeBuilder.build();
    }

    /**
     * 答题通过通知的直接交换机
     * @return directExchange
     */
    @Bean("directExchange")
    public DirectExchange directExchange(){
        ExchangeBuilder exchangeBuilder = ExchangeBuilder.directExchange(RabbitMqConstants.DIRECT_QUESTION_EXCHANGE);
        // 开启持久化
        exchangeBuilder.durable(true);
        return exchangeBuilder.build();
    }

    /**
     * 绑定广播队列到广播交换机上
     * @param queue     队列
     * @param exchange  交换机
     * @return 包含绑定信息的容器
     */
    @Bean
    public Binding bindingFanoutQueueExchange(@Qualifier("fanoutQueue") Queue queue,
                                          @Qualifier("fanoutExchange") FanoutExchange exchange){
        return BindingBuilder.bind(queue).to(exchange);
    }

    /**
     * 绑定直接队列到直接交换机上
     * @param queue     队列
     * @param exchange  交换机
     * @return 包含绑定信息的容器
     */
    @Bean
    public Binding bindingDirectQueueExchange(@Qualifier("directQueue") Queue queue,
                                              @Qualifier("directExchange") DirectExchange exchange){
        return BindingBuilder.bind(queue).to(exchange).with(RabbitMqConstants.DIRECT_QUESTION_ROUTING_KEY);
    }


    /**
     * container工厂，用于创建一个MessageListenerContainer接收消息
     * @param cachingConnectionFactory 缓存连接工厂
     * @param errorHandler             错误处理器
     * @return containerFactory
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(CachingConnectionFactory cachingConnectionFactory,
                                                                               ErrorHandler errorHandler) {

        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        // 连接工厂
        factory.setConnectionFactory(cachingConnectionFactory);
        // 信息转换器
        factory.setMessageConverter(new Jackson2JsonMessageConverter());
        // 确认模式（人为调用方法应答）
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        // 最少消费者数量
        factory.setConcurrentConsumers(5);
        // 最大消费者数量
        factory.setMaxConcurrentConsumers(10);
        // 设置每次请求发送给每个消费者的消息数量
        factory.setPrefetchCount(100);
        // channel的事务
        factory.setChannelTransacted(false);
        // 事务当中可以批量处理的数量
        factory.setBatchSize(20);
        // 拒绝重放，防止产生循环
        factory.setDefaultRequeueRejected(false);
        // 错误处理器
        factory.setErrorHandler(errorHandler);
        return factory;
    }

}
