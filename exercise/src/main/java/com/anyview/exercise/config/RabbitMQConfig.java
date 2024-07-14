package com.anyview.exercise.config;

import com.anyview.exercise.service.constant.MqConstant;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Configuration;

/**
 * @author ou`zi`ming
 * @date 2024年07月14日21时
 *       discription
 */
@Configuration
public class RabbitMQConfig implements SmartLifecycle {

    private final ConnectionFactory connectionFactory;
    private RabbitAdmin rabbitAdmin;
    private boolean isRunning = false;

    public RabbitMQConfig(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public void start() {
        rabbitAdmin = new RabbitAdmin(connectionFactory);
        checkAndCreateQueueIfNotExistes(MqConstant.COMPLEX_QUEUE_NAME);
        checkAndCreateQueueIfNotExistes(MqConstant.SIMPLE_QUEUE_NAME);
        checkAndCreateQueueIfNotExistes(MqConstant.SIMPLE_EXCHANGE_NAME);
        checkAndCreateQueueIfNotExistes(MqConstant.SIMPLE_ROUTINGKET_NAME);
        isRunning = true;
    }

    @Override
    public void stop() {
        isRunning = false;
    }

    @Override
    public boolean isRunning() {
        return isRunning;
    }

    private void checkAndCreateQueueIfNotExistes(String queueName) {
        Queue queue = new Queue(queueName, true, false, false);
        if (!rabbitAdmin.getQueueProperties(queueName).containsKey("QUEUE_NAME")) {
            rabbitAdmin.declareQueue(queue);
        }
    }

    @Override
    public int getPhase() {
        // 控制启动顺序，数值越小越早启动
        return Integer.MIN_VALUE;
    }
}