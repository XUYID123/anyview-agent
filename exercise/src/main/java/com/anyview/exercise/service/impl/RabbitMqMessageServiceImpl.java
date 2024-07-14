package com.anyview.exercise.service.impl;

import com.anyview.exercise.service.CodeBaseService;
import com.anyview.exercise.service.ExerciseComplexityService;
import com.anyview.exercise.service.RabbitMqMessageService;
import com.anyview.exercise.service.constant.MqConstant;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * @author dyr
 * @data 2022/3/8
 * @apiNote
 */
@Service
@Slf4j
public class RabbitMqMessageServiceImpl implements RabbitMqMessageService {

    @Autowired
    private CodeBaseService codeBaseService;

    @Resource
    private ExerciseComplexityService exerciseComplexityService;

    @Resource(name = "codeBaseExecutor")
    private ThreadPoolExecutor codeBaseExecutor;

    private Lock lock= new ReentrantLock();

    @Override
    @RabbitListener(queuesToDeclare = @Queue(MqConstant.SIMPLE_QUEUE_NAME))
    @RabbitHandler
    public void incrementalDetectionConsumer(Map map, Channel channel, Message message) {
        codeBaseExecutor.execute(new Runnable() {
            @Override
            public void run() {
                Object eid = map.get("eid");
                Long eId = Long.valueOf(String.valueOf(eid));
                lock.lock();
                try {
                    codeBaseService.incrementalDetection(eId);
                    channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
                } catch (IOException e) {
                    log.info("消息{}接收失败", message.getMessageProperties().getDeliveryTag());
                    try {
                        channel.basicReject(message.getMessageProperties().getDeliveryTag(), true);
                    } catch (IOException ex) {
                        log.info("消息{}拒绝失败", message.getMessageProperties().getDeliveryTag());
                    }
                }finally {
                    lock.unlock();
                }
            }
        });
    }

    @Override
    @RabbitListener(queuesToDeclare = @Queue(MqConstant.COMPLEX_QUEUE_NAME))
    @RabbitHandler
    public void codeComplexityCalculationConsumer(Map map, Channel channel, Message message) {
        Object eid = map.get("eid");
        Long eId = Long.valueOf(String.valueOf(eid));
        try {
            exerciseComplexityService.calculateComplexity(eId);
            channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
        }catch (IOException e) {
            log.info("消息{}接收失败", message.getMessageProperties().getDeliveryTag());
            try {
                channel.basicReject(message.getMessageProperties().getDeliveryTag(), true);
            } catch (IOException ex) {
                log.info("消息{}拒绝失败", message.getMessageProperties().getDeliveryTag());
            }
        }
    }
}