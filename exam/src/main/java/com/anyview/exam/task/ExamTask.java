package com.anyview.exam.task;

import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.SocketMsg;
import com.anyview.entity.ExamPlan;
import com.anyview.exam.controller.WebSocketController;
import com.anyview.exam.service.*;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/10/30
 */
@Component
@Slf4j
public class ExamTask {

    @Autowired
    ExamPlanService examPlanService;

    @Autowired
    ScoreTableService scoreTableService;

    @Autowired
    WebSocketController websocketController;

    @Autowired
    RedisService redisService;

    @Value("${xxl.job.executor.port}")
    private Integer port;
    /**
     * 刷新频率
     */
    @Value("${scheduled.frequency}")
    int frequency;

    @XxlJob("examJobHandler")
    public void task() {
        log.info("{}执行器执行",port);
        // 获取所有不是结束状态的测验
        List<ExamPlan> examPlanList1 = examPlanService.taskFind();
        long systemTime = System.currentTimeMillis();
        boolean sendFlag = false;
        SocketMsg<List<ExamPlan>> socketMsg = new SocketMsg<>();
        for (ExamPlan examPlan : examPlanList1) {
            // 自动开始，处于未开始状态，但已经过了测验设置的准备开始时间的测验
            if (examPlan.isAutoStart() && examPlan.isNoStartStatus()
                    && systemTime >= examPlan.getPreparedStartTime().getTime()) {
                // 未开始状态变为准备状态
                examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.prepare.getValue());
                examPlan.setDoneTime(0);
                sendFlag = true;
                examPlanService.update(examPlan);
                socketMsg.setType(ExamplanEnum.ExamSocketMsgType.prepareExam.getType());
            } else if (examPlan.isPrepareStatus() && systemTime >= examPlan.getStartTime().getTime()) {
                // 准备变进行
                examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.starting.getValue());
                sendFlag = true;
                examPlanService.update(examPlan);
                socketMsg.setType(ExamplanEnum.ExamSocketMsgType.startExam.getType());
            } else if (examPlan.isStartingStatus()
                    && systemTime >= (examPlan.getStartTime().getTime() + (examPlan.getDuration() * 60 * 1000))) {
                // 测验结束
                examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.end.getValue());
                examPlan.setUpdateDate(new Date());
                sendFlag = true;
                examPlanService.update(examPlan);
                ExamPlan updateScoreExamPlan = examPlanService.find(examPlan.getEpId());
                socketMsg.setType(ExamplanEnum.ExamSocketMsgType.endExam.getType());
                // DONE: 解决缺考者无scoreTable的问题
                scoreTableService.afterExamAddScoreTable(updateScoreExamPlan);
            } else if (examPlan.isNeedUpdateDoneTime()) {
                examPlan.setDoneTime(examPlan.getDoneTime() + frequency);
                examPlanService.update(examPlan);
            }
            if (sendFlag) {
                //查出详细的测验信息
                ExamPlan examByEpId = examPlanService.findDetailedExamByEpId(examPlan.getEpId());
                //更新redis
                List<Long> classIds = examPlanService.findClassIdsByEpId(examPlan.getEpId());
                redisService.setExamPlan(examByEpId, classIds);
                //推送消息到Mq
                socketMsg.setContent(Collections.singletonList(examByEpId));
                socketMsg.setCurrentTime(new Date());
                websocketController.sendExamSocketMsgToTeacherAndStudent(socketMsg);
                sendFlag = false;
            }

        }
    }

}
 