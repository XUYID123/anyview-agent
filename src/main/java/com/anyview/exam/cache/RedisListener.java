package com.anyview.exam.cache;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.parser.Feature;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.dto.StudentExamStatus;
import com.anyview.exam.handler.ExamWebSocketMessageHandler;
import com.anyview.exam.service.ExamPlanService;
import com.anyview.exam.service.TeacherService;
import com.anyview.exam.websocket.WebsocketServer;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @author junfu
 * @description
 * @date 2021/10/16 14:32
 */
@Component
@Slf4j
@Deprecated
public class RedisListener{

    @Autowired
    private ExamPlanService examPlanService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private ExamWebSocketMessageHandler webSocketMessageHandler;

    /**
     * 监听exam channel传来的信息
     * @param message message
     */
    @SneakyThrows
    @Deprecated
    public void examRedisMsg(String message) {
//        log.info("channel：{}，发来消息", ExamplanEnum.EXAM_CHANNEL);
//        Object parse = JSON.parse(message);
//        String messageBody = parse.toString();
//        ExamRedisMsg<?> examRedisMsg = JSON.parseObject(messageBody,ExamRedisMsg.class, Feature.OrderedField);
//        WebsocketServer.sendObjectMessage(examRedisMsg.getContent(), examRedisMsg.getRoleId(), examRedisMsg.getUserId());
    }

    /**
     * TODO: gdb通知
     * 监听题目通过传来的消息
     * @param message message
     */
    @SneakyThrows
    public void questionPassMsg(String message) {
//        log.info("channel：{}，发来消息", ExamplanEnum.QUESTION_PASS_CHANNEL);
//        Object parse = JSON.parse(message);
//        String messageBody = parse.toString();
//        ExamRedisMsg<?> examRedisMsg = JSON.parseObject(messageBody,ExamRedisMsg.class, Feature.OrderedField);
//        ExamReInfo examReInfo = JSONObject.parseObject(examRedisMsg.getContent().toString(), ExamReInfo.class);
//        Long isExamPlanOrTeacherId = teacherService.findTeacherIdByvId(examReInfo.getVId(), examReInfo.getClassId());
//        WebsocketServer websocketServer = new WebsocketServer();
//        websocketServer.setSession(null);
//        websocketServer.setUserId(examRedisMsg.getUserId());
//        websocketServer.setRoleId(examRedisMsg.getRoleId());
//        websocketServer.setWebsocketController(null);
//        // DONE: 题目通过时停止计时, 此处基于每个未通过的题目只会发送一次该消息，防止停止了别的题目的计时
//        webSocketMessageHandler.checkQuestionTime(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.checkQuestionTime.getType()), websocketServer);
//
//        // 判断是否是测验中
//        if(isExamPlanOrTeacherId != null){
//            StudentExamStatus examStatus = new StudentExamStatus(examRedisMsg.getUserId(),
//                    examRedisMsg.getRoleId(),
//                    ExamplanEnum.ExamSocketMsgType.examExerciseChange.getType(),
//                    examReInfo.getNowExerciseId(),
//                    ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
//            examPlanService.sendStudentExamStatus(examReInfo.getVId(), examReInfo.getClassId(),
//                    examStatus, isExamPlanOrTeacherId);
//        }
    }
}
