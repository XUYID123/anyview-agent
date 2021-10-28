package com.anyview.exam.service.Impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.ExamplanEnum;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ExamPlan;
import com.anyview.entity.Exercise;
import com.anyview.entity.Scheme;
import com.anyview.entity.ScoreTable;
import com.anyview.exam.service.*;
import com.anyview.exam.websocket.WebsocketServer;
import com.anyview.utils.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.xml.ws.handler.LogicalHandler;
import java.io.IOException;
import java.util.*;

@Service
@Slf4j
public class WebsocketServiceImpl implements WebsocketService {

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

    @Autowired
    private AccessControlService accessControlService;

    private final static Map<Integer, ExamplanEnum.ExamSocketMsgType> typeMap;

    static {
        typeMap = new HashMap<>();
        Arrays.stream(ExamplanEnum.ExamSocketMsgType.values()).forEach(item -> typeMap.put(item.getType(), item));
    }

    @Override
    public void dealwithMessage(ExamSocketMsg examSocketMsg, WebsocketServer websocketServer) throws IOException {
        ExamReInfo examReInfo = null;
        //判断账号是否已经在其他地方登陆
        String token = examSocketMsg.getToken();
        UserInfo user = JwtUtil.getCurrentUser(token);
        if(user.isStudent() && !accessControlService.isCurrentUser(user, JwtUtil.getIssuedAt(JwtUtil.getBody(token)).getTime())){
                log.warn("用户{}被强制登出，因该账号在其他地方登录",user.getName());
                //当前旧token的用户已经再次登陆，此token失效
                websocketServer.getSession().close();
        }
        switch (Objects.requireNonNull(typeMap.get(examSocketMsg.getType()))) {
            //成功接收消息回复
            case receivedSuccessfully:
                break;
            //心跳
            case heartBeatReq:
                websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.heartBeatReq.getType(), examSocketMsg.getTimestamp()));
                break;
            // 获取历史测验
            case getHistoryExamReq:
                List<ExamPlan> examPlanList = examPlanService.getHistoryExamPlanBySid(websocketServer.getUserId());
                websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.getHistoryExamRes.getType(), examPlanList, examSocketMsg.getTimestamp()));
                break;
            // 获取考试安排
            case getExamPlanReq:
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
                    websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.noUsedableExamRes.getType(), examSocketMsg.getTimestamp()));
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
                break;
            // 获取作业表
            case getOneSchemeReq:
                Long startTime=System.currentTimeMillis();
                examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
                Scheme scheme = schemeService.findAndCatalog(examReInfo.getVId(), websocketServer.getUserId(), examReInfo.getClassId());
                websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.getOneSchemeRes.getType(),scheme, examSocketMsg.getTimestamp()));
                log.info("总共花了{}毫秒初始化一个学生的信息",System.currentTimeMillis()-startTime);
                break;
            //切换题目
            case shangeExerciseReq:
                examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
                Exercise exercise = exerciseService.find(examReInfo.getNextExerciseId());
                //更改状态为进行中
                exercise.setExerciseStatus(1);
                exerciseService.update(exercise);
                websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.changeExerciseRes.getType(), "请求切换题目成功", examSocketMsg.getTimestamp()));
                break;
            //交卷请求
            case submitExamReq:
                examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
                //判断当前测验状态是否可交卷
                ExamPlan examPlan = examPlanService.findByClassIdAndVID(examReInfo.getVId(), examReInfo.getClassId());
                if(examPlan.isNoStartStatus() || examPlan.isPrepareStatus())
                    websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.submitFailRes.getType(), examSocketMsg.getTimestamp()));
                //保存成绩表
                if(scoreTableService.insert(new ScoreTable(websocketServer.getUserId(), examReInfo.getVId(), examReInfo.getClassId())) > 0) {
                    //将学生状态改为已交卷状态
                    studentService.updateLoginStatus(websocketServer.getUserId(), 2);
                    websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.submitSuccessRes.getType(), examSocketMsg.getTimestamp()));
                }
                break;
            //是否已交卷
            case ifSubmitedReq:
                examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
                ScoreTable bySVC = scoreTableService.findBySVC(websocketServer.getUserId(), examReInfo.getVId(), examReInfo.getClassId());
                //未交卷
                if (bySVC == null) {
                    websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.unSubmitRes.getType(), examSocketMsg.getTimestamp()));
                } else {
                    websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.submitedRes.getType(), examSocketMsg.getTimestamp()));
                }
                break;
            //未定义消息，错误
            default:
                websocketServer.sendObjectMessgae(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.unknownRequest.getType(), examSocketMsg.getTimestamp()));
        }
    }
}
