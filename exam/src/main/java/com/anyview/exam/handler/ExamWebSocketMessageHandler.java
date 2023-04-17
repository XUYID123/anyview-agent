package com.anyview.exam.handler;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exam.annotation.ExamType;
import com.anyview.exam.controller.WebSocketController;
import com.anyview.exam.service.*;
import com.anyview.exam.util.RedisUtil;
import com.anyview.utils.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.*;

/**
 * @author junfu
 * @date 2021/10/29 19:17
 */
@Transactional
@Component
@Slf4j
public class ExamWebSocketMessageHandler {

    @Resource
    private CatalogService catalogService;


    @Autowired
    private ScoreTableService scoreTableService;

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private ExamPlanService examPlanService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private WebSocketController websocketController;


    @Resource
    private WebSocketFeignService webSocketFeignService;

    /**
     * 根据socketMsg中的token获取user信息
     * @param socketMsg
     * @return
     */
    private UserInfo getUserBySocketMsg(SocketMsg<?> socketMsg){
        return JwtUtil.getCurrentUser(socketMsg.getToken());
    }

    /**
     * 获取该生所在班级本学期已结束的测验
     * @param socketMsg
     */
    @ExamType(type = 215)
    public void getHistoryExam(SocketMsg<?> socketMsg) {
        UserInfo user = getUserBySocketMsg(socketMsg);
        List<ExamPlan> examPlanList = examPlanService.getHistoryExamPlanBySid(user.getId());
        webSocketFeignService.sendMessage(SocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.getHistoryExamRes.getType(),
                        examPlanList, socketMsg.getTimestamp()));
    }

    @ExamType(type = 206)
    public void getExamPlan(SocketMsg<?> socketMsg) {
        UserInfo user = getUserBySocketMsg(socketMsg);
        List<ExamPlan> currentExamPlans = new ArrayList<>();
        //解决存在多班级情况
        studentService.findCurrentClassBySid(user.getId()).forEach(classId -> {
            ExamPlan examPlan = (ExamPlan) RedisUtil.get(ExamplanEnum.EXAMPLAN_REDIS_PRE + classId);
            if (examPlan != null) {
                //当前学生对应这场测验的班级id
                examPlan.setClassId(classId);
                currentExamPlans.add(examPlan);
            }
        });
        if (currentExamPlans.size() == 0) {
            webSocketFeignService.sendMessage(SocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.noUsedableExamRes.getType(), socketMsg.getTimestamp()));
        } else {
            Integer type = null;
            switch (currentExamPlans.get(0).getExamStatus()) {
                case 1:
                    type = ExamplanEnum.ExamSocketMsgType.prepareExam.getType();
                    break;
                //进行中
                case 0:
                    type = ExamplanEnum.ExamSocketMsgType.startExam.getType();
                    break;
                //已结束
                case 3:
                    type = ExamplanEnum.ExamSocketMsgType.endExam.getType();
                    break;
                default:
            }
            webSocketFeignService.sendMessage(SocketMsg.getInstance(type, currentExamPlans, socketMsg.getTimestamp()));
        }
    }

    @ExamType(type = 207)
    public void getOneScheme(SocketMsg<?> socketMsg) {
        UserInfo user = getUserBySocketMsg(socketMsg);
        Long userId = user.getId();
        long startTime = System.currentTimeMillis();
        ExamReInfo examReInfo = JSONObject.parseObject(socketMsg.getContent().toString(), ExamReInfo.class);
        Scheme scheme = schemeService.findAndCatalog(examReInfo.getVId(), userId, examReInfo.getClassId());
        ScoreTable scoreTable = scoreTableService.findBySVC(userId, examReInfo.getVId(), examReInfo.getClassId());
        // 初次生成
        if (scoreTable == null) {
            scoreTableService.createScoreTable(userId, examReInfo.getVId(), examReInfo.getClassId());
            scoreTable = scoreTableService.findBySVC(userId, examReInfo.getVId(), examReInfo.getClassId());
            // 缺考 >> 进行中
            StudentExamStatus studentExamStatus = new StudentExamStatus(scoreTable.getSid(),
                    EnumConstants.authorityEnum.student.getValue(),
                    ExamplanEnum.ExamSocketMsgType.examStatusChange.getType(),
                    ExamplanEnum.StudentExamStatusEnum.starting.getValue());
            websocketController.sendStudentExamStatus(examReInfo.getVId(), examReInfo.getClassId(), studentExamStatus, null);
        }
        // 冗余
        if (scoreTable.getIsCommitted() == null) {
            scoreTable.setIsCommitted(0);
        }
        webSocketFeignService.sendMessage(SocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.getOneSchemeRes.getType(), scheme, socketMsg.getTimestamp()));
        log.info("总共花了{}毫秒初始化一个学生的信息", System.currentTimeMillis() - startTime);
    }

    @ExamType(type = 208)
    public void submitExam(SocketMsg<?> socketMsg) {
        UserInfo user = getUserBySocketMsg(socketMsg);
        Long userId = user.getId();
        ExamReInfo examReInfo = JSONObject.parseObject(socketMsg.getContent().toString(), ExamReInfo.class);
        //判断当前测验状态是否可交卷
        ExamPlan examPlan = examPlanService.findByClassIdAndVID(examReInfo.getVId(), examReInfo.getClassId());
        if (examPlan.isNoStartStatus() || examPlan.isPrepareStatus()) {
            webSocketFeignService.sendMessage(SocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.submitFailRes.getType(), socketMsg.getTimestamp()));
            return;
        }
        // 没初始化分数表, 用于判断缺考状态不能直接>>提交
        ScoreTable scoreTable = scoreTableService.findBySVC(userId, examReInfo.getVId(), examReInfo.getClassId());
        if (scoreTable == null) {
            webSocketFeignService.sendMessage(SocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.submitFailRes.getType(), socketMsg.getTimestamp()));
            return;
        }
        // 将学生状态改为已交卷状态
        List<CatalogInfo> catalogInfos = catalogService.getCatalogs(examReInfo.getVId(), userId, examReInfo.getClassId());
        if (catalogInfos.stream().noneMatch(catalogInfo -> ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(catalogInfo.getExerciseStatus()))) {
            // 全部完成，说明算是提前交卷
            scoreTable.setIsCommitted(1);
        } else {
            scoreTable.setIsCommitted(2);
        }
        if (scoreTableService.update(scoreTable) > 0) {
            // 发送给教师/管理员前端 学生状态-进行中>>已提交
            StudentExamStatus studentExamStatus = new StudentExamStatus(scoreTable.getSid(),
                    EnumConstants.authorityEnum.student.getValue(),
                    ExamplanEnum.ExamSocketMsgType.examStatusChange.getType(),
                    ExamplanEnum.StudentExamStatusEnum.submit.getValue());
            websocketController.sendStudentExamStatus(examReInfo.getVId(), examReInfo.getClassId(), studentExamStatus, null);
            webSocketFeignService.sendMessage(SocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.submitSuccessRes.getType(), socketMsg.getTimestamp()));
        }
    }

    @ExamType(type = 217)
    public void ifSubmited(SocketMsg<?> socketMsg) {
        UserInfo user = getUserBySocketMsg(socketMsg);
        ExamReInfo examReInfo = JSONObject.parseObject(socketMsg.getContent().toString(), ExamReInfo.class);
        ScoreTable scoreTable = scoreTableService.findBySVC(user.getId(), examReInfo.getVId(), examReInfo.getClassId());
        // 直接缺考状态
        if (scoreTable == null) {
            webSocketFeignService.sendMessage(SocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.unSubmitRes.getType(), socketMsg.getTimestamp()));
            return;
        }
        // 未交卷
        if (scoreTable.getIsCommitted() == 0) {
            webSocketFeignService.sendMessage(SocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.unSubmitRes.getType(), socketMsg.getTimestamp()));
            return;
        }
        webSocketFeignService.sendMessage(SocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.submitedRes.getType(), socketMsg.getTimestamp()));
    }
}