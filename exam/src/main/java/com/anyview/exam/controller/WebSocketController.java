package com.anyview.exam.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.anyview.constants.EnumConstants;
import com.anyview.dto.MqMsg;
import com.anyview.dto.SocketMsg;
import com.anyview.entity.ExamPlan;
import com.anyview.exam.annotation.ExamType;
import com.anyview.exam.handler.ExamWebSocketMessageHandler;
import com.anyview.exam.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.*;

/**
 * @author linjz
 */
@RestController
@RequestMapping("/websocket")
public class WebSocketController {


    @Resource
    private MqMessageService mqMessageService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private ExamPlanService examPlanService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private ManagerService managerService;



    private static Map<Integer, Method> methodMap = new HashMap<>();

    public static ExamWebSocketMessageHandler examWebSocketMessageHandler;


    @Autowired
    public void setWebsocketController(ExamWebSocketMessageHandler examWebSocketMessageHandler) {
       WebSocketController.examWebSocketMessageHandler = examWebSocketMessageHandler;
    }

    static {

        //初始化methodMap
        Method[] methods = ReflectionUtils.getDeclaredMethods(ExamWebSocketMessageHandler.class);

        for (Method method : methods) {
            if (method.getAnnotation(ExamType.class) != null) {
                methodMap.put(method.getAnnotation(ExamType.class).type(), method);
            }
        }
    }
    /**
     * exam模块对ws模块提供的处理消息接口
     * 如果exam可以处理该消息就返回true，否则返回false
     */
    @RequestMapping("/handle")
    public  <T> boolean handleMessage(SocketMsg<?> socketMsg){
        Method method = methodMap.get(socketMsg.getType());
        if (method != null) {
            ReflectionUtils.invokeMethod(method, examWebSocketMessageHandler, socketMsg);
            return true;
        }
        return false;
    }


    /**
     * 调用mq推送广播消息
     * @param mqMsg 需要推送的消息
     */
    public void sendExamMqMsgToMq(MqMsg<?> mqMsg) {
        mqMessageService.sendFanoutMessage(JSON.toJSONString(mqMsg, SerializerFeature.WriteMapNullValue));
    }


    /**
     * 向该测验相关的老师或者校级管理员发送学生测验状态变更信息
     * @param vId 测验对应的作业表
     * @param classId 学生所在的班级
     * @param t 学生测验状态变更信息
     * @param createExamUserId 创建该测验的老师或者管理员（若为管理员，则值为-1L）
     * @param <T>
     */
    @RequestMapping("/examstatus")
    public <T> void sendStudentExamStatus(@RequestParam("vId") Long vId,@RequestParam("classId") Long classId,@RequestParam("t") T t, @RequestParam("createExamUserId")Long createExamUserId){
        MqMsg<T> mqMsg = new MqMsg<>();
        mqMsg.setContent(t);
        if(createExamUserId == null){
            createExamUserId = teacherService.findTeacherIdByvId(vId, classId);
        }
        if(createExamUserId == null){
            return;
        }
        // 向教师发送,-1L表示是校级管理员发布的
        if(createExamUserId != -1L){
            mqMsg.setUserId(createExamUserId);
            mqMsg.setRoleId(EnumConstants.authorityEnum.teacher.getValue());
            sendExamMqMsgToMq(mqMsg);
        }
        Set<Long> adminIds = new HashSet<>(managerService.findByClassId(classId));
        // 向所有该校的校级管理员发送消息
        if(adminIds.size() != 0){
            mqMsg.setRoleId(EnumConstants.authorityEnum.schoolManager.getValue());
            adminIds.forEach(e -> {
                mqMsg.setUserId(e);
                sendExamMqMsgToMq(mqMsg);
            });
        }
    }

    /**
     * 将测验消息推送给老师和学生
     * @param socketMsg
     */
    public void sendExamSocketMsgToTeacherAndStudent(SocketMsg<List<ExamPlan>> socketMsg) {
        if (socketMsg == null) {
            return;
        }
        // TODO 这部分怎么看都觉得别扭，examSocketMsg有关于测验变更的type值，但是给老师发送的消息却仅仅只是examPlan，而给学生却是examSocketMsg，没有统一，而且给学生发的消息明明只需要一个examPlan就可以了，却把整个List传过去，这部分先不乱动，不知道前端写的怎么样，怕一改动和前端对不上了
        socketMsg.getContent().forEach(examPlan -> {
            //推给测验创建者
            sendExamMqMsgToMq(new MqMsg<>(examPlan, examPlan.getCreatePersonRoleId(), examPlan.getCreatePersonId()));
        });
        //推给学生
        sendExamSocketMsgToStudent(socketMsg);
    }

    /**
     * 将测验信息推送给与该测验相关的每一个学生
     * @param socketMsg
     */
    public void sendExamSocketMsgToStudent(SocketMsg<List<ExamPlan>> socketMsg) {
        // 遍历每一个测验
        socketMsg.getContent().forEach(examPlan -> {
            // 找到测验每一个班级里的每一个学生
            examPlanService.findClassIdsByEpId(examPlan.getEpId()).forEach(classId -> {
                examPlan.setClassId(classId);
                studentService.findByClassId(classId).forEach(student ->
                        sendExamMqMsgToMq(new MqMsg<>(
                                socketMsg, student.getRoleId(), student.getId()))
                );
            });
        });
    }


}
