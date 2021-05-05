package com.anyview.exam.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.entity.ExamPlan;
import com.anyview.entity.Exercise;
import com.anyview.entity.Scheme;
import com.anyview.entity.ScoreTable;
import com.anyview.exam.service.*;
import com.anyview.exam.websocket.WebsocketServer;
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
     * 将测验转台消息推送给相关相关人员
     *
     * @param examSocketMsg
     */
    public void sendExamMeaasge(ExamSocketMsg<List<ExamPlan>> examSocketMsg) {
        if (examSocketMsg == null) {
            return;
        }
        examSocketMsg.getContent().forEach(examPlan -> {
            //发给创建者（教师/管理员）
            WebsocketServer.sendObjectMessgae(examPlan, examPlan.getCreatePersonRoleId(), examPlan.getCreatePersonId());
            //发给学生
            sendToStudent(examSocketMsg);
        });

    }

    public void sendToStudent(ExamSocketMsg<List<ExamPlan>> examSocketMsg) {
        //发给学生
        examPlanService.findClassIdsByEpId(examSocketMsg.getContent().get(0).getEpId()).forEach(classId ->
                studentService.findByClassId(classId).forEach(student -> {
                    examSocketMsg.getContent().get(0).setClassId(classId);
                    WebsocketServer.sendObjectMessgae(examSocketMsg, student.getRoleId(), student.getId());
                }
        ));

    }
}
