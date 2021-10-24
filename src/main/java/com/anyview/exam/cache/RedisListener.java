package com.anyview.exam.cache;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.parser.Feature;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.entity.ExamPlan;
import com.anyview.exam.controller.WebsocketController;
import com.anyview.exam.websocket.WebsocketServer;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * @author junfu
 * @description
 * @date 2021/10/16 14:32
 */
@Component
@Slf4j
public class RedisListener implements MessageListener {

    @SneakyThrows
    @Override
    public void onMessage(Message message, byte[] bytes) {
        log.info("channel：{}，发来消息", ExamplanEnum.EXAM_CHANNEL);

        Object parse = JSON.parse(message.getBody());
        String messageBody = parse.toString();
        ExamRedisMsg examRedisMsg = JSON.parseObject(messageBody,ExamRedisMsg.class, Feature.OrderedField);
        WebsocketServer.sendObjectMessgae(examRedisMsg.getContent(), examRedisMsg.getRoleId(), examRedisMsg.getUserId());

    }
}
