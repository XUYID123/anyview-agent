package com.anyview.exam.task;

import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.entity.ExamPlan;
import com.anyview.exam.controller.WebsocketController;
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
    StudentService studentService;

    @Autowired
    ScoreTableService scoreTableService;

    @Autowired
    WebsocketController websocketController;

    @Autowired
    RedisService redisService;

    @Value("${xxl.job.executor.port}")
    private Integer port;
    /**
     * 刷新频率
     */
    @Value("${scheduled.frequency}")
    int frequency;

    //@Scheduled(cron = "${scheduled.cron}")
    @XxlJob("examJobHandler")
    public void task() {
        log.info("{}执行器执行",port);
        List<ExamPlan> examPlanList1 = examPlanService.taskFind();
        long systemTime = System.currentTimeMillis();
        boolean sendFlag = false;
        ExamSocketMsg<List<ExamPlan>> examSocketMsg = new ExamSocketMsg();
        for (ExamPlan examPlan : examPlanList1) {
            if (examPlan.isAutoStart() && examPlan.isNoStartStatus()
                    && systemTime >= examPlan.getPreparedStartTime().getTime()) {
                // 未开始变为准备
                examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.prepare.getValue());
                examPlan.setDoneTime(0);
                sendFlag = true;
                examPlanService.update(examPlan);
                examSocketMsg.setType(ExamplanEnum.ExamSocketMsgType.prepareExam.getType());
            } else if (examPlan.isPrepareStatus() && systemTime >= examPlan.getStartTime().getTime()) {
                // 准备变进行
                examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.starting.getValue());
                sendFlag = true;
                examPlanService.update(examPlan);
                examSocketMsg.setType(ExamplanEnum.ExamSocketMsgType.startExam.getType());
            } else if (examPlan.isStartingStatus()
                    && systemTime >= (examPlan.getStartTime().getTime() + (examPlan.getDuration() * 60 * 1000))) {
                // 测验结束
                examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.end.getValue());
                sendFlag = true;
                examPlanService.update(examPlan);
                // 从redis中获取的examPlan好像是有序列化的问题还是怎样
                // vId显示不对
                log.info("测验{}:{}", examPlan.getEpId(), examPlan);
                ExamPlan updateScoreExamPlan = examPlanService.find(examPlan.getEpId());
                examSocketMsg.setType(ExamplanEnum.ExamSocketMsgType.endExam.getType());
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
                //推送消息到redis
                examSocketMsg.setContent(Collections.singletonList(examByEpId));
                examSocketMsg.setCurrentTime(new Date());
                websocketController.sendExamMeaasgeToRedis(examSocketMsg);
                sendFlag = false;
            }

        }
    }

}
 