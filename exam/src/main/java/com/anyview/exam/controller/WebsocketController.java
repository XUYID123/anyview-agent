package com.anyview.exam.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.anyview.constants.EnumConstants;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.dto.ResultDto;
import com.anyview.entity.ExamPlan;
import com.anyview.exam.service.*;
import com.anyview.exam.websocket.WebsocketServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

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

    /**
     * 将测验转台消息推送到redis
     *
     * @param examSocketMsg
     */
    public void sendExamMessageToRedis(ExamSocketMsg<List<ExamPlan>> examSocketMsg) {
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
                    mqMessageService.sendFanoutMessage(
                            JSON.toJSONString(new ExamRedisMsg<>(
                                            examSocketMsg, student.getRoleId(), student.getId()),
                                    SerializerFeature.WriteMapNullValue));
                })
        );
    }

    public void sendExamRedisMsgToManagerOrTeacher(ExamRedisMsg<?> examRedisMsg) {
        mqMessageService.sendFanoutMessage(JSON.toJSONString(examRedisMsg, SerializerFeature.WriteMapNullValue));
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
            sendExamRedisMsgToManagerOrTeacher(examRedisMsg);
        }
        Set<Long> adminIds = new HashSet<>(managerService.findByClassId(classId));
        // 向管理员发送消息
        if (adminIds.size() != 0) {
            adminIds.forEach(e -> {
                examRedisMsg.setUserId(e);
                examRedisMsg.setRoleId(EnumConstants.authorityEnum.schoolManager.getValue());
                sendExamRedisMsgToManagerOrTeacher(examRedisMsg);
            });
        }
    }

    @GetMapping("/count/student")
    public ResultDto<?> countStudent() {
        return ResultDto.buildSuccessData(WebsocketServer.countUser(EnumConstants.authorityEnum.student.getValue()));
    }

    @GetMapping("/count")
    public ResultDto<?> count() {
        return ResultDto.buildSuccessData(WebsocketServer.count());
    }

}
