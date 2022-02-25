package com.anyview.exam.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.parser.Feature;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.dto.StudentExamStatus;
import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.handler.ExamWebSocketMessageHandler;
import com.anyview.exam.service.ExamPlanService;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.exam.service.PracticeService;
import com.anyview.exam.service.TeacherService;
import com.anyview.exam.util.RedisUtil;
import com.anyview.exam.websocket.WebsocketServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.Set;

/**
 * 执行单次延期任务调度
 * @author Makonike
 * @date 2022-02-11 22:03
 **/
@Component
@Slf4j
public class NotifyTask {

    @Resource
    private RedisUtil redisUtil;

    @Resource
    private PracticeService practiceService;

    @Resource
    private PracticeExerciseService practiceExerciseService;

    @Resource
    private TeacherService teacherService;

    @Resource
    private ExamWebSocketMessageHandler webSocketMessageHandler;

    @Resource
    private ExamPlanService examPlanService;

    /**
     * 延迟消息：检测学生在线状态
     * @param lockKey 锁key
     */
    public void notifyOnlineTokenCheck(String lockKey){

        while(!redisUtil.setIfAbsent(RedisConstants.ONLINE_TIME_CHECK_LOCK_KEY,
                RedisConstants.LOCK_KEY_VALUE, RedisConstants.LOCK_KEY_TIME)){
            // 锁已经存在， 返回
            try {
                Thread thread = Thread.currentThread();
                thread.wait(100);
            } catch (InterruptedException e) {
                log.warn("线程被中断！");
            }
        }
        log.info("任务'notifyOnlineTokenCheck'开始执行");

        // 拉取最新消息（已过时的）
        Object object = pull(RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK);

        if(object == null){
            log.info("任务'notifyOnlineTokenCheck'执行完成，未处理任何事件");
            redisUtil.del(RedisConstants.ONLINE_TIME_CHECK_LOCK_KEY);
            return ;
        }
        String key = (String)object;
        log.info("msg:'{}'", key);
        if(!"".equals(key)){
            String[] split = key.split(";");
            if(split.length == 2){
                String userId = split[0];
                String roleId = split[1];
                WebsocketServer.expTimeToCloseOneSession(Long.parseLong(userId), Long.parseLong(roleId));
                // 防止重复提醒
                redisUtil.zSetRemove(RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK, userId + ";" + roleId);
            }
        }
        log.info("任务'notifyOnlineTokenCheck'执行完成");
        redisUtil.del(RedisConstants.ONLINE_TIME_CHECK_LOCK_KEY);

    }

    /**
     * 延迟任务：检测和修改练习结束状态以及自动批改
     * @param lockKey 锁key
     */
    public void notifyPracticeStatusFinish(String lockKey){
        while (!redisUtil.setIfAbsent(RedisConstants.PRACTICE_STATUS_CHANGE_LOCK_KEY,
                RedisConstants.LOCK_KEY_VALUE, RedisConstants.LOCK_KEY_TIME)){
            // 锁已经存在
            Thread thread = Thread.currentThread();
            try {
                thread.wait(100);
            } catch (InterruptedException e) {
                log.warn("线程被中断");
            }
        }
        log.info("任务'notifyPracticeStatusFinish'开始执行");
        // 拉取最新消息
        Object object = pull(RedisConstants.Z_SET_KEY_FOR_PRACTICE);
        if(object == null){
            log.info("任务'notifyPracticeStatusFinish'执行完成，未处理任何事件");
            redisUtil.del(RedisConstants.PRACTICE_STATUS_CHANGE_LOCK_KEY);
            return ;
        }
        Long practiceId = (Long)object;
        log.info("msg:'{}'", practiceId);
        // 修改做题状态为已完成
        practiceService.changeStatusToFinish(practiceId);
        // 自动批改
        if (!practiceExerciseService.autoEvaluatePractice(practiceId)) {
            log.warn("自动批改练习失败:'{}'", practiceId);
        }

        log.info("任务'notifyPracticeStatusFinish'执行完成");
        redisUtil.del(RedisConstants.PRACTICE_STATUS_CHANGE_LOCK_KEY);
    }

    /**
     * 接受来自gdb的题目通过通知，截止题目计时并向教师发送状态变更信息
     * @param message 信息
     */
    public void questionPassHandler(String message){
        // 转换格式
        Object parse = JSON.parse(message);
        String messageBody = parse.toString();
        ExamRedisMsg<?> examRedisMsg = JSON.parseObject(messageBody,ExamRedisMsg.class, Feature.OrderedField);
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
        if(isExamPlanOrTeacherId != null){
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
     * TODO: 分布式处理，数据一致性 zSetRangeWithScore, zSetRemove 等
     * @param key key
     * @return success return value, else return null
     */
    public Object pull(String key){
        // 获取序列，目前一次处理一条数据
        Set<ZSetOperations.TypedTuple<Object>> objects = redisUtil.zSetRangeWithScore(key, 0, System.currentTimeMillis(), 0, 1);
        // 判空
        if(objects == null || objects.size() == 0){
            // 这种情况是延迟队列的消息是无效消息，延期更改了或者其他原因
            return null;
        }
        for (ZSetOperations.TypedTuple<Object> object : objects) {
            log.info("pull event:'{}'---now:'{}'", Objects.requireNonNull(object.getScore()).longValue(), System.currentTimeMillis());
            if(Objects.requireNonNull(object.getScore()).longValue() < System.currentTimeMillis()){
                // 获取延期事件成功
                log.info("start to handle delayed event:'{}', delay time:'{}'", object.getValue(), Objects.requireNonNull(object.getScore()).longValue());
                redisUtil.zSetRemove(RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK, object.getValue());
                return object.getValue();
            }
        }
        return null;
    }


}
