package com.anyview.exam.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.entity.ExamPlan;
import com.anyview.entity.Exercise;
import com.anyview.entity.Scheme;
import com.anyview.entity.ScoreTable;
import com.anyview.exam.service.*;
import com.anyview.exam.service.Impl.ExamPlanServiceImpl;
import com.anyview.exam.util.RedisPublisher;
import com.anyview.exam.websocket.WebsocketServer;
import jdk.nashorn.internal.runtime.options.LoggingOption;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

import java.util.*;

/**
 * @Author CZM
 * @create 2020/11/2
 */
@Controller
@Slf4j
public class WebsocketController {

    @Autowired
    private StudentService studentService;

    @Autowired
    private ExamPlanService examPlanService;


    @Autowired
    private WebsocketService websocketService;



    /**
     * 处理websocket消息
     *
     * @param message
     * @param websocketServer
     */
    public void dealwithMessage(String message, WebsocketServer websocketServer) {
        log.info(message);
        ExamSocketMsg examSocketMsg = JSON.parseObject(message, ExamSocketMsg.class);
        websocketService.dealwithMessage(examSocketMsg,websocketServer);
    }

    /**
     * 将测验转台消息推送到redis
     *
     * @param examSocketMsg
     */
    public void sendExamMeaasgeToRedis(ExamSocketMsg<List<ExamPlan>> examSocketMsg) {
        if (examSocketMsg == null) {
            return;
        }

        examSocketMsg.getContent().forEach(examPlan -> {
            //推到redis
            //推给测验创建者
            sendExamRedisMsgToManagerOrTeacher(new ExamRedisMsg<>(examPlan, examPlan.getCreatePersonRoleId(), examPlan.getCreatePersonId()));
            //推给学生
            sendExamRedisMsgToStudent(examSocketMsg);

        });

    }

    public void sendExamRedisMsgToStudent(ExamSocketMsg<List<ExamPlan>> examSocketMsg) {
        //发给学生
        examPlanService.findClassIdsByEpId(examSocketMsg.getContent().get(0).getEpId()).forEach(classId ->
                studentService.findByClassId(classId).forEach(student -> {
                    examSocketMsg.getContent().get(0).setClassId(classId);
                    RedisPublisher.publish(ExamplanEnum.EXAM_CHANNEL,
                            JSON.toJSONString(new ExamRedisMsg<>(examSocketMsg, student.getRoleId(), student.getId())));
                })
        );
    }

    public void sendExamRedisMsgToManagerOrTeacher(ExamRedisMsg examRedisMsg){
        RedisPublisher.publish(ExamplanEnum.EXAM_CHANNEL,JSON.toJSONString(examRedisMsg));
    }

}
