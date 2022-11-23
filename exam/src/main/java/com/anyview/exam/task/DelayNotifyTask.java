package com.anyview.exam.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.parser.Feature;
import com.anyview.constants.EventEnum;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.dto.StudentExamStatus;
import com.anyview.entity.DelayEvent;
import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.dao.DelayEventDao;
import com.anyview.exam.handler.ExamWebSocketMessageHandler;
import com.anyview.exam.service.ExamPlanService;
import com.anyview.exam.service.PracticeService;
import com.anyview.exam.service.TeacherService;
import com.anyview.exam.util.RedisUtil;
import com.anyview.exam.websocket.WebsocketServer;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xxl.job.core.handler.annotation.XxlJob;
import io.lettuce.core.RedisException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.IterableUtils;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.*;

/**
 * 执行延期任务调度
 *
 * @author Makonike
 * @date 2022-02-11 22:03
 **/
@Component
@Slf4j
public class DelayNotifyTask {

    @Resource
    private PracticeService practiceService;

    @Resource
    private TeacherService teacherService;

    @Resource
    private ExamWebSocketMessageHandler webSocketMessageHandler;

    @Resource
    private ExamPlanService examPlanService;


    @Resource
    private DelayEventDao delayEventDao;

    /**
     * 延迟消息：检测学生在线状态
     */
    @XxlJob("notifyOnlineTokenCheck")
    public void notifyOnlineTokenCheck() {
        log.info("任务'notifyOnlineTokenCheck'开始执行");

        // 拉取最新消息（已过时的）
        Set<Object> objects = pull(RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK);

        if (IterableUtils.isEmpty(objects)) {
            log.info("任务'notifyOnlineTokenCheck'执行完成，未处理任何事件");
            return;
        }
        for (Object object : objects) {
            String key = (String) object;
            if (StringUtils.hasLength(key)) {
                String[] split = key.split("-");
                if (split.length == 2) {
                    String roleId = split[0];
                    String userId = split[1];
                    WebsocketServer.expTimeToCloseOneSession(Long.parseLong(userId), Long.parseLong(roleId));
                }
            }
            log.info("finish onlineTimeCheck:'{}'", key);
        }
        log.info("任务'notifyOnlineTokenCheck'执行完成");
    }

    /**
     * 延迟任务：检测和修改练习结束状态以及自动批改
     */
    @XxlJob("notifyPracticeStatusFinish")
    public void notifyPracticeStatusFinish() {
        log.info("任务'notifyPracticeStatusFinish'开始执行");
        // 拉取最新消息
        Set<Object> objects = pull(RedisConstants.Z_SET_KEY_FOR_PRACTICE);
        if (IterableUtils.isEmpty(objects)) {
            log.info("任务'notifyPracticeStatusFinish'执行完成，未处理任何事件");
            return;
        }
        for (Object object : objects) {
            Long practiceId = Long.valueOf(String.valueOf(object));
            // 修改做题状态为已完成
            practiceService.changeStatusToFinish(practiceId);
            log.info("finish:'{}'", practiceId);
            // 自动批改
            if (!practiceService.autoEvaluatePractice(practiceId)) {
                log.warn("自动批改练习失败:'{}'", practiceId);
            }
            log.info("finish autoEvaluate:'{}'", practiceId);
        }
        log.info("任务'notifyPracticeStatusFinish'执行完成");
    }

    /**
     * 接受来自gdb的题目通过通知，截止题目计时并向教师发送状态变更信息
     *
     * @param message 信息
     */
    public void questionPassHandler(String message) {
        // 转换格式
        Object parse = JSON.parse(message);
        String messageBody = parse.toString();
        ExamRedisMsg<?> examRedisMsg = JSON.parseObject(messageBody, ExamRedisMsg.class, Feature.OrderedField);
        ExamReInfo examReInfo = JSONObject.parseObject(examRedisMsg.getContent().toString(), ExamReInfo.class);
        // 查询是否是exam中，如果是，返回教师id
        Long isExamPlanOrTeacherId = teacherService.findTeacherIdByvId(examReInfo.getVId(), examReInfo.getClassId());
        WebsocketServer websocketServer = new WebsocketServer();
        websocketServer.setSession(null);
        websocketServer.setUserId(examRedisMsg.getUserId());
        websocketServer.setRoleId(examRedisMsg.getRoleId());
        websocketServer.setWebsocketController(null);
        // DONE: 题目通过时停止计时, 此处基于每个未通过的题目只会发送一次该消息，防止停止了别的题目的计时
        webSocketMessageHandler.checkQuestionTime(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.checkQuestionTime.getType()), websocketServer);
        log.info("用户:'{}', 题目已通过:'{}'", examRedisMsg.getUserId(), examReInfo.getNowExerciseId());
        // 判断是否是测验中
        if (isExamPlanOrTeacherId != null) {
            StudentExamStatus examStatus = new StudentExamStatus(examRedisMsg.getUserId(),
                    examRedisMsg.getRoleId(),
                    ExamplanEnum.ExamSocketMsgType.examExerciseChange.getType(),
                    examReInfo.getNowExerciseId(),
                    ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue());
            examPlanService.sendStudentExamStatus(examReInfo.getVId(), examReInfo.getClassId(),
                    examStatus, isExamPlanOrTeacherId);
        }
    }

    /**
     * 拉取zSet最新的延期事件
     *
     * @param key key
     * @return success return value, else return null
     */
    public synchronized Set<Object> pull(String key) {
        long now = System.currentTimeMillis();
        Set<Object> list = new HashSet<>();
        try {
            // 目前一次处理2000条数据
            Set<ZSetOperations.TypedTuple<Object>> objects = RedisUtil.zSetRangeWithScore(key, 0, now, 0, 2000);
            // 判空
            if (IterableUtils.isEmpty(objects)) {
                return null;
            }
            for (ZSetOperations.TypedTuple<Object> object : objects) {
                log.info("pull event:'{}'---now:'{}'", Objects.requireNonNull(object.getScore()).longValue(), now);
                if (Objects.requireNonNull(object.getScore()).longValue() < now && !list.contains(object.getValue())) {
                    // 获取延期事件成功
                    log.info("start to handle delayed event:'{}', delay time:'{}'", object.getValue(), Objects.requireNonNull(object.getScore()).longValue());
                    // 防止重复消费
                    // 因为俩事件的member不同，所以不会冲突, 后续可以结合设计模式来调整
                    if (RedisConstants.Z_SET_KEY_FOR_PRACTICE.equals(key)) {
                        delayEventDao.delete(new QueryWrapper<DelayEvent>()
                                .eq("member", object.getValue())
                                .eq("type", EventEnum.DelayEventEnum.practiceFinish.getValue()));
                    } else if (RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK.equals(key)) {
                        delayEventDao.delete(new QueryWrapper<DelayEvent>()
                                .eq("member", object.getValue())
                                .eq("type", EventEnum.DelayEventEnum.onlineTimeCheck.getValue()));
                    }
                    try {
                        RedisUtil.zSetRemove(key, object.getValue());
                    } catch (RedisException e) {
                        e.printStackTrace();
                    }
                    list.add(object.getValue());
                } else {
                    break;
                }
            }
        } catch (RedisException e) {
            List<DelayEvent> objects = new ArrayList<>();
            if (RedisConstants.Z_SET_KEY_FOR_PRACTICE.equals(key)) {
                objects = delayEventDao.selectList(new QueryWrapper<DelayEvent>()
                        .eq("type", EventEnum.DelayEventEnum.practiceFinish.getValue())
                        .orderByDesc("score")
                        .last("limit 2000"));
            } else if (RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK.equals(key)) {
                objects = delayEventDao.selectList(new QueryWrapper<DelayEvent>()
                        .eq("type", EventEnum.DelayEventEnum.onlineTimeCheck.getValue())
                        .orderByDesc("score")
                        .last("limit 2000"));
            }
            for (DelayEvent object : objects) {
                log.info("pull event:'{}'---now:'{}'", Objects.requireNonNull(object.getScore()), now);
                if (Objects.requireNonNull(object.getScore()) < now && !list.contains(object.getMember())) {
                    // 获取延期事件成功
                    log.info("start to handle delayed event:'{}', delay time:'{}'", object.getMember(), Objects.requireNonNull(object.getScore()));
                    // 防止重复消费
                    if (RedisConstants.Z_SET_KEY_FOR_PRACTICE.equals(key)) {
                        delayEventDao.delete(new QueryWrapper<DelayEvent>()
                                .eq("member", object.getMember())
                                .eq("type", EventEnum.DelayEventEnum.practiceFinish.getValue()));
                    } else if (RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK.equals(key)) {
                        delayEventDao.delete(new QueryWrapper<DelayEvent>()
                                .eq("member", object.getMember())
                                .eq("type", EventEnum.DelayEventEnum.onlineTimeCheck.getValue()));
                    }
                    list.add(object.getMember());
                } else {
                    break;
                }
            }
        }
        return list;
    }
}