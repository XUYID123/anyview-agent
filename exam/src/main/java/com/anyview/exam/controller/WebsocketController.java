package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.entity.ExamPlan;
import com.anyview.exam.service.*;
import com.anyview.exam.websocket.WebsocketServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

import javax.annotation.Resource;
import java.util.*;

/**
 * @author CZM & zxd
 * @date   2020/11/2
 */
@Controller
@Slf4j
public class WebsocketController {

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

    public void sendExamMessage(ExamSocketMsg<List<ExamPlan>> examSocketMsg) {
        if (examSocketMsg == null || examSocketMsg.getContent().isEmpty()) {
            return;
        }
        examSocketMsg.getContent().forEach(examPlan -> {
            WebsocketServer.sendObjectMessage(examPlan, examPlan.getCreatePersonRoleId(), examPlan.getCreatePersonId());
            sendExamMsgToStudent(examSocketMsg);
        });

    }

    public void sendExamMsgToStudent(ExamSocketMsg<List<ExamPlan>> examSocketMsg) {
        //发给学生
        examPlanService.findClassIdsByEpId(examSocketMsg.getContent().get(0).getEpId()).forEach(classId ->
                studentService.findByClassId(classId).forEach(student -> {
                    examSocketMsg.getContent().get(0).setClassId(classId);
                    WebsocketServer.sendObjectMessage(examSocketMsg, student.getRoleId(), student.getId());
                })
        );
    }

    public void sendExamMsg(ExamRedisMsg<?> examRedisMsg) {
        WebsocketServer.sendObjectMessage(examRedisMsg.getContent(), examRedisMsg.getRoleId(), examRedisMsg.getUserId());
    }


    public <T> void sendStudentExamStatus(Long vId, Long classId, T t, Long createExamUserId) {
        ExamRedisMsg<T> examRedisMsg = new ExamRedisMsg<>();
        examRedisMsg.setContent(t);
        if (createExamUserId == null) {
            createExamUserId = teacherService.findTeacherIdByvId(vId, classId);
        }
        // 向教师发送
        if (createExamUserId != -1L) {
            examRedisMsg.setUserId(createExamUserId);
            examRedisMsg.setRoleId(EnumConstants.authorityEnum.teacher.getValue());
            sendExamMsg(examRedisMsg);
        }
        Set<Long> adminIds = new HashSet<>(managerService.findByClassId(classId));
        // 向管理员发送消息
        if (adminIds.size() != 0) {
            adminIds.forEach(e -> {
                examRedisMsg.setUserId(e);
                examRedisMsg.setRoleId(EnumConstants.authorityEnum.schoolManager.getValue());
                sendExamMsg(examRedisMsg);
            });
        }
    }

}
