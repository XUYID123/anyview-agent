package com.anyview.exercise.config;

import com.anyview.exercise.service.constant.MqConstant;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Configuration;

/**
 * @author ou`zi`ming
 * @date 2024年07月14日21时
 *       discription
 */

@Configuration
public class RabbitMQConfig implements ApplicationListener<ApplicationReadyEvent> {

    private final ConnectionFactory connectionFactory;
    private RabbitAdmin rabbitAdmin;

    public RabbitMQConfig(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        rabbitAdmin = new RabbitAdmin(connectionFactory);
        checkAndCreateQueueIfNotExistes(MqConstant.COMPLEX_QUEUE_NAME);
        checkAndCreateQueueIfNotExistes(MqConstant.SIMPLE_QUEUE_NAME);
        checkAndCreateQueueIfNotExistes(MqConstant.SIMPLE_EXCHANGE_NAME);
        checkAndCreateQueueIfNotExistes(MqConstant.SIMPLE_ROUTINGKET_NAME);
    }

    private void checkAndCreateQueueIfNotExistes(String queueName) {
        Queue queue = new Queue(queueName, true, false, false); // durable, not exclusive, not auto-delete
        // Check if the result of getQueueProperties is null before accessing it
        if (rabbitAdmin.getQueueProperties(queueName) == null) {
            rabbitAdmin.declareQueue(queue);
        } else {
            // If not null, check if it contains the key "QUEUE_NAME"
            if (!rabbitAdmin.getQueueProperties(queueName).containsKey("QUEUE_NAME")) {
                rabbitAdmin.declareQueue(queue);
            }
        }
    }
}