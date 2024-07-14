package com.anyview.exercise.config;

import com.anyview.exercise.service.constant.MqConstant;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
/**
 * @author ou`zi`ming
 * @date 2024年07月14日21时
 * discription
 */
@Configuration
public class RabbitMQConfig {

    private final ConnectionFactory connectionFactory;
    private RabbitAdmin rabbitAdmin;

    public RabbitMQConfig(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @PostConstruct
    public void init() {
        rabbitAdmin = new RabbitAdmin(connectionFactory);
        checkAndCreateQueueIfNotExistes(MqConstant.COMPLEX_QUEUE_NAME);
        checkAndCreateQueueIfNotExistes(MqConstant.SIMPLE_QUEUE_NAME);
        checkAndCreateQueueIfNotExistes(MqConstant.SIMPLE_EXCHANGE_NAME);
        checkAndCreateQueueIfNotExistes(MqConstant.SIMPLE_ROUTINGKET_NAME);
    }

    private void checkAndCreateQueueIfNotExistes(String queueName) {
        Queue queue = new Queue(queueName, true, false, false); // durable, not exclusive, not auto-delete
        try {
            if (!rabbitAdmin.getQueueProperties(queueName).contains(queue)) {
                rabbitAdmin.declareQueue(queue);
            }
        } catch (Exception e) {
            // 处理可能的异常，例如无权限创建队列等
            e.printStackTrace();
        }
    }
}
