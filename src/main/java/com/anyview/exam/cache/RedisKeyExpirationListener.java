package com.anyview.exam.cache;

import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.service.RedisService;
import com.anyview.exam.websocket.WebsocketServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.listener.KeyExpirationEventMessageListener;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

/**
 * redis监听过期key
 * TODO: 暂时使用，未来会更换为mq延时队列
 * @author Makonike
 * @date 2021-11-30 16:16
 **/
@Component
@Slf4j
public class RedisKeyExpirationListener extends KeyExpirationEventMessageListener {

    @Autowired
    private RedisService redisService;

    /**
     * 需要修改redis配置
     * 将默认配置notify-keyspace-events的值为"",修改为 notify-keyspace-events Ex
     */
    public RedisKeyExpirationListener(RedisMessageListenerContainer listenerContainer) {
        super(listenerContainer);
    }

    /**
     * 针对redis数据失效事件，进行数据处理
     * 作用
     * 1. 用于监控用户的token是否失效（如果在界面停留2h后，服务端会主动关闭session，此时需要重新登录）
     * 2. 用于一个课堂练习结束后自动批改和更改状态
     * @param message 失效的key
     * @param pattern pattern
     */
    @Override
    public void onMessage(Message message, byte[] pattern) {
        // 失效的key
        String key = message.toString();
        if(key == null){
            return ;
        }

        if(key.startsWith(RedisConstants.ONLINE_TOKEN_CHECK)){
            if(!redisService.setIfAbsent(RedisConstants.ONLINE_TIME_CHECK_LOCK_KEY + key,
                                     RedisConstants.LOCK_KEY_VALUE, RedisConstants.LOCK_KEY_TIME)){
                // 锁已经存在， 返回false
                return ;
            }
        }
        // 从失效key中筛选相应key 区分各种操作
        if(key.startsWith(RedisConstants.ONLINE_TOKEN_CHECK)){
            //
            String userIdAndRoleId = key.replace(RedisConstants.ONLINE_TOKEN_CHECK, "");
            if("".equals(userIdAndRoleId)){
                return;
            }
            String[] split = userIdAndRoleId.split(";");
            if(split.length < 2){
                return;
            }
            String userId = split[0];
            String roleId = split[1];
            WebsocketServer.expTimeToCloseOneSession(Long.parseLong(userId), Long.parseLong(roleId));
        }

        // 删除冗余锁
        redisService.delete(RedisConstants.ONLINE_TIME_CHECK_LOCK_KEY + key);
    }
}
