package com.anyview.websocket.service.Impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.parser.Feature;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.MqMsg;
import com.anyview.dto.SocketMsg;
import com.anyview.dto.StudentExamStatus;
import com.anyview.websocket.constants.RabbitMqConstants;
import com.anyview.websocket.handler.WebSocketMessageHandler;
import com.anyview.websocket.service.ExamFeignService;
import com.anyview.websocket.service.MqMessageService;
import com.anyview.websocket.service.TeacherService;
import com.anyview.websocket.server.WebSocketServer;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.Date;

/**
 * 基于rabbit mq的业务处理类，包括向队列发布消息以及接受消息
 * @author Makonike
 * @date 2022-02-12 12:37
 **/
@Slf4j
@Service
public class MqMessageServiceImpl implements MqMessageService {

    @Resource
    private RabbitTemplate rabbitTemplate;


    @Resource
    private TeacherService teacherService;


    @Resource
    private WebSocketMessageHandler webSocketMessageHandler;


    @Resource
    private ExamFeignService examFeignService;

    /**
     * 指定交换机路由发送消息
     * @param exchange      交换机
     * @param routingKey    路由键
     * @param message       信息
     */
    @Override
    public void sendMessage(String exchange, String routingKey, Object message) {
        rabbitTemplate.convertAndSend(exchange, routingKey, message);
        log.info("'指定路由发送信息' time:{},exchange:{},routing-key:{},消息:{}",
                new Date(), exchange, routingKey, message);
    }

    /**
     * 发送广播信息
     * @param msg 信息
     */
    @Override
    public void sendFanoutMessage(Object msg){
        rabbitTemplate.convertAndSend(RabbitMqConstants.FANOUT_EXCHANGE_NAME, "", msg);
        log.info("'发送广播信息' time:{},消息:{}", new Date(), msg);
    }

    /**
     * 发送延迟信息
     * @param ttl 延迟时间(ms)
     * @param msg 信息
     */
    @Override
    public void sendMessageWithExpireTime(String exchange, String routingKey, Integer ttl, Object msg) {
        rabbitTemplate.convertAndSend(exchange, routingKey,
                msg, message -> {
                    message.getMessageProperties().setDelay(ttl);
                    return message;
                });
        log.info("'发送延迟信息' time:{},exchange:{},routing-key:{},ttl:{},消息:{}",
                new Date(), exchange, routingKey, ttl, msg);
    }

    /**
     * 广播队列监听器，用于传递信息（消费者）
     * @param message 信息
     * @param channel 信道
     */
    @Override
    @RabbitListener(queues = {"#{queueConfig.FANOUT_QUEUE_NAME}"})
    public void fanoutMsgReceiver(Message message, Channel channel) {
        // delivery_tag是消息投递序号，每个channel对应一个(long类型)，从1开始到9223372036854775807范围，在手动消息确认时可以对指定delivery_tag的消息进行ack、nack、reject等操作
        final long deliveryTag = message.getMessageProperties().getDeliveryTag();
        log.info("'收到广播信息' now:'{}',receive msg:'{}',conn:'{}'", new Date(), new String(message.getBody()), channel.getConnection());
        try {
            // deliveryTag：消息投递序号 multiple：是否批量处理.true:将一次性ack所有小于deliveryTag的消息（ack：确认消息）
            channel.basicAck(deliveryTag, false);
            // DONE: service code
            Object parse = JSON.parse(message.getBody());
            String messageBody = parse.toString();
            MqMsg<?> mqMsg = JSON.parseObject(messageBody, MqMsg.class, Feature.OrderedField);
            WebSocketServer.sendObjectMessage(mqMsg.getContent(), mqMsg.getRoleId(), mqMsg.getUserId());
        } catch (IOException e) {
            log.error("消息接受'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
            try {
                // deliveryTag：消息投递序号 requeue：true则重新入队列，否则丢弃或者进入死信队列。
                channel.basicReject(deliveryTag, true);
            } catch (IOException ex) {
                log.error("拒绝消息失败'{}'", deliveryTag);
            }
        } catch (Exception e){
            log.error("消息处理'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
            e.printStackTrace();
        }

    }

    /**
     * 直接队列监听器，用于监听做题通过的处理通知（消费者）
     * @param message 信息
     * @param channel 信道
     */
    @Override
    @RabbitListener(queues = {RabbitMqConstants.DIRECT_QUESTION_QUEUE})
    public void questionPassReceiver(Message message, Channel channel) {
        // delivery_tag是消息投递序号，每个channel对应一个(long类型)，从1开始到9223372036854775807范围，在手动消息确认时可以对指定delivery_tag的消息进行ack、nack、reject等操作
        final long deliveryTag = message.getMessageProperties().getDeliveryTag();
        log.info("'收到广播信息' now:'{}',receive msg:'{}',conn:'{}'", new Date(), new String(message.getBody()), channel.getConnection());
        try {
            // deliveryTag：消息投递序号 multiple：是否批量处理.true:将一次性ack所有小于deliveryTag的消息（ack：确认消息）
            channel.basicAck(deliveryTag, false);
            // DONE: service code
            questionPassHandler(new String(message.getBody()));
        } catch (IOException e) {
            log.error("消息接受'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
            try {
                // deliveryTag：消息投递序号 requeue：true则重新入队列，否则丢弃或者进入死信队列。
                channel.basicReject(deliveryTag, true);
            } catch (IOException ex) {
                log.error("拒绝消息失败'{}'", deliveryTag);
            }
        } catch (Exception e){
            log.error("消息处理'{}':'{}'失败！", deliveryTag, new String(message.getBody()));
        }
    }

    /**
     * 接受来自gdb的题目通过通知，截止题目计时并向教师发送状态变更信息
     *
     * @param message 信息
     */
    public void questionPassHandler(String message) {
        // 转换格式
        Object parse = JSON.parse(message);
        String messageBody = parse.toString();
        MqMsg<?> mqMsg = JSON.parseObject(messageBody, MqMsg.class, Feature.OrderedField);
        ExamReInfo examReInfo = JSONObject.parseObject(mqMsg.getContent().toString(), ExamReInfo.class);
        // 查询是否是exam中，如果是，返回教师id
        Long isExamPlanOrTeacherId = teacherService.findTeacherIdByvId(examReInfo.getVId(), examReInfo.getClassId());
        WebSocketServer websocketServer = new WebSocketServer();
        websocketServer.setSession(null);
        websocketServer.setUserId(mqMsg.getUserId());
        websocketServer.setRoleId(mqMsg.getRoleId());
        // DONE: 题目通过时停止计时, 此处基于每个未通过的题目只会发送一次该消息，防止停止了别的题目的计时
        webSocketMessageHandler.checkQuestionTime(SocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.checkQuestionTime.getType()), websocketServer);
        log.info("用户:'{}', 题目已通过:'{}'", mqMsg.getUserId(), examReInfo.getNowExerciseId());
        // 判断是否是测验中
        if (isExamPlanOrTeacherId != null) {
            StudentExamStatus examStatus = new StudentExamStatus(mqMsg.getUserId(),
                    mqMsg.getRoleId(),
                    ExamplanEnum.ExamSocketMsgType.examExerciseChange.getType(),
                    examReInfo.getNowExerciseId(),
                    ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
            examFeignService.sendStudentExamStatus(examReInfo.getVId(), examReInfo.getClassId(),
                    examStatus, isExamPlanOrTeacherId);
        }
    }

}
