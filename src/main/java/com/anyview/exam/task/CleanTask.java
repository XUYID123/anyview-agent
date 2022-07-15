package com.anyview.exam.task;

import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.handler.ExamWebSocketMessageHandler;
import com.anyview.exam.service.ExamPlanService;
import com.anyview.exam.service.PracticeService;
import com.anyview.exam.service.TeacherService;
import com.anyview.exam.util.RedisUtil;
import com.anyview.exam.websocket.WebsocketServer;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 用于定时扫描清除参与session
 * @author Makonike
 * @date 2022-07-15 16:52
 **/
@Slf4j
@Component
public class CleanTask {

    @Resource
    private RedisUtil redisUtil;

    @Resource
    private PracticeService practiceService;

    @Resource
    private TeacherService teacherService;

    @Resource
    private ExamWebSocketMessageHandler webSocketMessageHandler;

    @Resource
    private ExamPlanService examPlanService;

    /**
     * 清理残余session
     */
    @XxlJob("cleanUpJobHandler")
    public void cleanUpResidual(){
        while(!redisUtil.setIfAbsent(RedisConstants.ONLINE_TIME_CHECK_LOCK_KEY,
                RedisConstants.LOCK_KEY_VALUE, RedisConstants.LOCK_KEY_TIME)){
            // 锁已经存在， 返回
            try {
                Thread.sleep(50L);
            } catch (InterruptedException e) {
                log.warn("线程被中断！");
            }
        }
        log.info("任务'cleanUpResidual'开始执行");

        // 拉取最新消息50条（已过时的，可能小于50）
        List<Object> objects = pullMultiply(RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK);

        // 释放锁
        redisUtil.del(RedisConstants.ONLINE_TIME_CHECK_LOCK_KEY);

        if(objects == null){
            log.info("任务'cleanUpResidual'执行完成，未处理任何事件");
            return ;
        }
        objects.forEach(object -> {
            String key = (String)object;
            log.info("msg:'{}'", key);
            if(!"".equals(key)){
                String[] split = key.split(";");
                if(split.length == 2){
                    String userId = split[0];
                    String roleId = split[1];
                    WebsocketServer.expTimeToCloseOneSession(Long.parseLong(userId), Long.parseLong(roleId));
                }
            }
        });
        log.info("任务'cleanUpResidual'执行完成");
    }

    /**
     * 拉取zSet最新的延期事件
     * TODO: 分布式处理，数据一致性 zSetRangeWithScore, zSetRemove 等
     * @param key key
     * @return success return value, else return null
     */
    public synchronized List<Object> pullMultiply(String key){
        // 获取序列，目前一次处理一条数据
        // 每一分钟执行50条
        Set<ZSetOperations.TypedTuple<Object>> objects = redisUtil.zSetRangeWithScore(key, 0, System.currentTimeMillis(), 0, 50);
        // 判空
        if(objects == null || objects.size() == 0){
            // 这种情况是延迟队列的消息是无效消息，延期更改了或者其他原因
            return null;
        }
        List<Object> list = new ArrayList<>();
        for (ZSetOperations.TypedTuple<Object> object : objects) {
            log.info("pull event:'{}'---now:'{}'", Objects.requireNonNull(object.getScore()).longValue(), System.currentTimeMillis());
            if(Objects.requireNonNull(object.getScore()).longValue() < System.currentTimeMillis()){
                // 获取延期事件成功
                log.info("start to handle delayed event:'{}', delay time:'{}'", object.getValue(), Objects.requireNonNull(object.getScore()).longValue());
                // 防止重复提醒
                redisUtil.zSetRemove(key, object.getValue());
                list.add(object.getValue());
            }
        }
        return list;
    }

}



