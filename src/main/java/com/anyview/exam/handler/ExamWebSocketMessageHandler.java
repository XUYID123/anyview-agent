package com.anyview.exam.handler;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.entity.ExamPlan;
import com.anyview.entity.Exercise;
import com.anyview.entity.Scheme;
import com.anyview.entity.ScoreTable;
import com.anyview.exam.annotation.ExamType;
import com.anyview.exam.service.*;
import com.anyview.exam.websocket.WebsocketServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @author junfu
 * @description
 * @date 2021/10/29 19:17
 */
@Component
@Slf4j
public class ExamWebSocketMessageHandler {

    @Autowired
    private RedisService redisService;

    @Autowired
    private ScoreTableService scoreTableService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private ExamPlanService examPlanService;

    @Autowired
    private StudentService studentService;

    @ExamType(type = 117)
    public void heartBeat(ExamSocketMsg examSocketMsg, WebsocketServer websocketServer){
        websocketServer.
                sendObjectMessgae(ExamSocketMsg.
                        getInstance(ExamplanEnum.ExamSocketMsgType.heartBeatReq.getType(),
                                examSocketMsg.getTimestamp()));
    }

    @ExamType(type = 215)
    public void getHistoryExam(ExamSocketMsg examSocketMsg, WebsocketServer websocketServer){
        List<ExamPlan> examPlanList = examPlanService.getHistoryExamPlanBySid(websocketServer.getUserId());
        websocketServer.sendObjectMessgae(ExamSocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.getHistoryExamRes.getType(),
                        examPlanList, examSocketMsg.getTimestamp()));
    }

    @ExamType(type = 206)
    public void getExamPlan(ExamSocketMsg examSocketMsg, WebsocketServer websocketServer){
        List<ExamPlan> currentExamPlans = new ArrayList<>();
        //解决存在多班级情况
        studentService.findClassBySid(websocketServer.getUserId()).forEach(classId -> {
            ExamPlan examPlan = redisService.getExamPlan(classId);
            if (examPlan != null) {
                //当前学生对应这场测验的班级id
                examPlan.setClassId(classId);
                currentExamPlans.add(examPlan);
            }
        });
        if (currentExamPlans.size() == 0) {
            websocketServer.sendObjectMessgae(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.noUsedableExamRes.getType(), examSocketMsg.getTimestamp()));
        } else {
            Integer type = null;
            switch (currentExamPlans.get(0).getExamStatus()) {
                //准备中
                case 1 : type = ExamplanEnum.ExamSocketMsgType.prepareExam.getType();
                    break;
                //进行中
                case 0 : type = ExamplanEnum.ExamSocketMsgType.startExam.getType();
                    break;
                //已结束
                case 3 : type = ExamplanEnum.ExamSocketMsgType.endExam.getType();
            }
            websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(type, currentExamPlans, examSocketMsg.getTimestamp()));

        }
    }

    @ExamType(type = 207)
    public void getOneScheme(ExamSocketMsg examSocketMsg, WebsocketServer websocketServer){
        Long startTime=System.currentTimeMillis();
        ExamReInfo examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
        Scheme scheme = schemeService.findAndCatalog(examReInfo.getVId(), websocketServer.getUserId(), examReInfo.getClassId());
        websocketServer.sendObjectMessgae(ExamSocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.getOneSchemeRes.getType(),scheme, examSocketMsg.getTimestamp()));
        log.info("总共花了{}毫秒初始化一个学生的信息",System.currentTimeMillis()-startTime);
    }

    @ExamType(type = 213)
    public void changeExercise(ExamSocketMsg examSocketMsg, WebsocketServer websocketServer){
        ExamReInfo examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
        Exercise exercise = exerciseService.find(examReInfo.getNextExerciseId());
        //更改状态为进行中
        exercise.setExerciseStatus(1);
        exerciseService.update(exercise);
        websocketServer.sendObjectMessgae(ExamSocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.changeExerciseRes.getType(),
                        "请求切换题目成功", examSocketMsg.getTimestamp()));
    }

    @ExamType(type = 208)
    public void submitExam(ExamSocketMsg examSocketMsg, WebsocketServer websocketServer){
        ExamReInfo examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
        //判断当前测验状态是否可交卷
        ExamPlan examPlan = examPlanService.findByClassIdAndVID(examReInfo.getVId(), examReInfo.getClassId());
        if(examPlan.isNoStartStatus() || examPlan.isPrepareStatus())
            websocketServer.sendObjectMessgae(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.submitFailRes.getType(), examSocketMsg.getTimestamp()));
        //保存成绩表
        if(scoreTableService.insert(new ScoreTable(websocketServer.getUserId(), examReInfo.getVId(), examReInfo.getClassId())) > 0) {
            //将学生状态改为已交卷状态
            studentService.updateLoginStatus(websocketServer.getUserId(), 2);
            websocketServer.sendObjectMessgae(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.submitSuccessRes.getType(), examSocketMsg.getTimestamp()));
        }
    }

    @ExamType(type = 217)
    public void ifSubmited(ExamSocketMsg examSocketMsg, WebsocketServer websocketServer){
        ExamReInfo examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
        ScoreTable bySVC = scoreTableService.findBySVC(websocketServer.getUserId(), examReInfo.getVId(), examReInfo.getClassId());
        //未交卷
        if (bySVC == null) {
            websocketServer.sendObjectMessgae(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.unSubmitRes.getType(), examSocketMsg.getTimestamp()));
            return;
        }
        websocketServer.sendObjectMessgae(ExamSocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.submitedRes.getType(), examSocketMsg.getTimestamp()));

    }
}
