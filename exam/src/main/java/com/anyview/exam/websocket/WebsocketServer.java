package com.anyview.exam.websocket;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.dto.UserInfo;
import com.anyview.exam.annotation.ExamType;
import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.controller.WebsocketController;
import com.anyview.exam.handler.ExamWebSocketMessageHandler;
import com.anyview.exam.service.AccessControlService;
import com.anyview.exam.util.RedisUtil;
import com.anyview.utils.JwtUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author CZM & cjf & Makonike
 * @date 2020/11/1
 */
@Slf4j
@Component
@Data
@ServerEndpoint("/websocket/{token}")
public class WebsocketServer {

    private static WebsocketController websocketController;

    private final static ObjectMapper objectMapper = new ObjectMapper();

    private Long roleId;

    private Long userId;

    private Session session;

    /**
     * 一级取角色，二级存对应用户
     */
    private static Map<Long, Map<Long, Session>> userSessions = new ConcurrentHashMap<>();

    private static Map<Integer, Method> methodMap = new HashMap<>();

    public static ExamWebSocketMessageHandler examWebSocketMessageHandler;

    public static AccessControlService accessControlService;

    public static RedisUtil redisUtil;

    @Autowired
    public void setWebsocketController(WebsocketController websocketController) {
        WebsocketServer.websocketController = websocketController;
    }

    @Autowired
    public void setRedisUtil(RedisUtil redisUtil){
        WebsocketServer.redisUtil = redisUtil;
        // 初始化为了防止重复初始化，在redisConfig中执行
    }

    static {
        userSessions.put(EnumConstants.authorityEnum.superManager.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.schoolManager.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.teacher.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.student.getValue(), new ConcurrentHashMap<>());

        //初始化methodMap
        Method[] methods = ReflectionUtils.getDeclaredMethods(ExamWebSocketMessageHandler.class);

        for(Method method:methods){
            if(method.getAnnotation(ExamType.class)!=null) {
                methodMap.put(method.getAnnotation(ExamType.class).type(),method);
            }
        }
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);

        this.roleId = currentUser.getRoleId();
        this.userId = currentUser.getId();
        this.session = session;
        log.info("{},{} 建立连接", roleId, userId);
        userSessions.get(roleId).put(userId, session);
        if(EnumConstants.authorityEnum.student.getValue().equals(roleId)){
            redisUtil.incr(RedisConstants.ONLINE_STUDENT_COUNT, RedisConstants.COMMON_REDIS_CR_VALUE);
        } else if(EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            redisUtil.incr(RedisConstants.ONLINE_TEACHER_COUNT, RedisConstants.COMMON_REDIS_CR_VALUE);
        } else if(EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
            redisUtil.incr(RedisConstants.ONLINE_SCHOOL_MANAGER_COUNT, RedisConstants.COMMON_REDIS_CR_VALUE);
        } else {
            redisUtil.incr(RedisConstants.ONLINE_SUPER_MANAGER_COUNT, RedisConstants.COMMON_REDIS_CR_VALUE);
        }
        // 学生上线，给教师端发信息
        if(EnumConstants.authorityEnum.student.getValue().equals(roleId)){
            ExamSocketMsg<?> examSocketMsg = new ExamSocketMsg<>();
            examSocketMsg.setType(ExamplanEnum.ExamSocketMsgType.studentOnLine.getType());
            Method method = methodMap.get(ExamplanEnum.ExamSocketMsgType.studentStatusChange.getType());
            if(method!=null){
                ReflectionUtils.invokeMethod(method, examWebSocketMessageHandler,examSocketMsg,this);
            }
        }

        // redis存储连接数
        log.info("---超  管websocket连接数---{}", countUser(EnumConstants.authorityEnum.superManager.getValue()));
        log.info("---管理员websocket连接数---{}", countUser(EnumConstants.authorityEnum.schoolManager.getValue()));
        log.info("---教  师websocket连接数---{}", countUser(EnumConstants.authorityEnum.teacher.getValue()));
        log.info("---学  生websocket连接数---{}", countUser(EnumConstants.authorityEnum.student.getValue()));
    }

    @OnClose
    public void onClose() {
        log.info("角色id:{}，用户id:{}，websocket连接关闭:{}",roleId, userId, session);

        close();
        // 学生下线，向教师发送信息
        if(EnumConstants.authorityEnum.student.getValue().equals(roleId)){
            ExamSocketMsg<?> examSocketMsg = new ExamSocketMsg<>();
            examSocketMsg.setType(ExamplanEnum.ExamSocketMsgType.studentOffLine.getType());
            Method method = methodMap.get(ExamplanEnum.ExamSocketMsgType.studentStatusChange.getType());
            if(method!=null){
                ReflectionUtils.invokeMethod(method, examWebSocketMessageHandler,examSocketMsg,this);
            }
        }
    }

    @OnError
    public void OnError(Throwable error) {
        log.error("websocket异常关闭:'{}', errorMessage:'{}', cause:'{}'", session, error.getMessage(), error.getCause());
        // 学生 断网下线，当作正常下线一般也向教师发送信息
    }

    @OnMessage
    public void OnMessage(String message) throws IOException {
        log.info("{} 发来消息：{}", session, message);
        //判断账号是否已经在其他地方登陆
        ExamSocketMsg<?> examSocketMsg = JSON.parseObject(message, ExamSocketMsg.class);
        String token = examSocketMsg.getToken();
        UserInfo user = JwtUtil.getCurrentUser(token);
        if(user.isStudent() &&
                !accessControlService
                        .isCurrentUser(user, JwtUtil.getIssuedAt(JwtUtil.getBody(token)).getTime())){
            log.warn("用户{}被强制登出，因该账号在其他地方登录",user.getName());
            //当前旧token的用户已经再次登陆，此token失效
            session.close();
        }

        if(examSocketMsg.getType().equals(ExamplanEnum.ExamSocketMsgType.receivedSuccessfully.getType())) {
            return;
        }
        // 心跳包刷新空闲时间
        if (ExamplanEnum.ExamSocketMsgType.heartBeatReq.getType().equals(examSocketMsg.getType())) {
            this.session.setMaxIdleTimeout(RedisConstants.TOKEN_LIVE_TIME);
        }

        // 用户有行动，刷新一下缓存
        // 防止心跳包一直刷新缓存
        if(user.isStudent() && !ExamplanEnum.ExamSocketMsgType.heartBeatReq.getType().equals(examSocketMsg.getType())){
            Method method = methodMap.get(ExamplanEnum.ExamSocketMsgType.flushTokenLive.getType());
            if(method!=null){
                ReflectionUtils.invokeMethod(method, examWebSocketMessageHandler,examSocketMsg,this);
            }
        }

        Method method = methodMap.get(examSocketMsg.getType());
        if(method!=null){
            ReflectionUtils.invokeMethod(method, examWebSocketMessageHandler,examSocketMsg,this);
            return;
        }
        //未定义消息，错误
        this.sendObjectMessage(ExamSocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.unknownRequest.getType(), examSocketMsg.getTimestamp()));
    }

    private void close() {
        if (session != null) {
            userSessions.get(roleId).remove(userId);
            try {
                session.close();
                if(EnumConstants.authorityEnum.student.getValue().equals(roleId)){
                    redisUtil.decr(RedisConstants.ONLINE_STUDENT_COUNT, RedisConstants.COMMON_REDIS_CR_VALUE);
                } else if(EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
                    redisUtil.decr(RedisConstants.ONLINE_TEACHER_COUNT, RedisConstants.COMMON_REDIS_CR_VALUE);
                } else if(EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
                    redisUtil.decr(RedisConstants.ONLINE_SCHOOL_MANAGER_COUNT, RedisConstants.COMMON_REDIS_CR_VALUE);
                } else {
                    redisUtil.decr(RedisConstants.ONLINE_SUPER_MANAGER_COUNT, RedisConstants.COMMON_REDIS_CR_VALUE);
                }
                log.info("---超  管websocket连接数---{}", countUser(EnumConstants.authorityEnum.superManager.getValue()));
                log.info("---管理员websocket连接数---{}", countUser(EnumConstants.authorityEnum.schoolManager.getValue()));
                log.info("---教  师websocket连接数---{}", countUser(EnumConstants.authorityEnum.teacher.getValue()));
                log.info("---学  生websocket连接数---{}", countUser(EnumConstants.authorityEnum.student.getValue()));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 滞留时间超时
     * @param userId 用户id
     * @param roleId 角色id
     */
    public static void expTimeToCloseOneSession(Long userId, Long roleId){
        if(!EnumConstants.authorityEnum.student.getValue().equals(roleId)){
            return ;
        }
        Session expSession = userSessions.get(roleId).get(userId);
        WebsocketServer websocketServer = new WebsocketServer();
        websocketServer.setUserId(userId);
        websocketServer.setRoleId(roleId);
        // 不在当前服务端
        if(expSession == null){
            return ;
        }
        log.warn("用户id:{}，角色id:{}, 在同一页面停滞时间过长", userId, roleId);
        // 给前端发条信息提示一下，如果没有回应直接关闭session
        Method method = methodMap.get(ExamplanEnum.ExamSocketMsgType.expTokenLive.getType());
        if(method!=null){
            ReflectionUtils.invokeMethod(method, examWebSocketMessageHandler,null, websocketServer);
        }

    }

    public void sendStringMessage(String message) {
        try {
            log.info("发送消息到客户端----roleId->{}----userId->{}",roleId,userId);
            // 防止空指针
            if(message == null){
                return ;
            }
            if (userSessions.get(roleId).get(userId) != null){
                userSessions.get(roleId).get(userId).getBasicRemote().sendText(message);
            }
        } catch (IOException e) {
            log.error("websocket发送消息:{} 失败,{}",message, e.getMessage());
        }
    }

    public void sendObjectMessage(Object message) {
        try {
            sendStringMessage(objectMapper.writeValueAsString(message));
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    /**
     * 推送给指定用户
     */
    public static void sendObjectMessage(Object message, Long roleId, Long userId) {
        try {
            if(userSessions.get(roleId).get(userId) != null) {
                log.info("发送消息到客户端----roleId->{}----userId->{}",roleId,userId);
                userSessions.get(roleId).get(userId).getBasicRemote().sendText(new ObjectMapper().writeValueAsString(message));
            }else{
                log.info("客户端----roleId->{}----userId->{}的session不存在该服务器端",roleId,userId);
            }
        } catch (IOException e) {
            log.error("websocket发送消息:{} 失败,{}",message, e.getMessage());
        }
    }

    /**
     * DONE: 计算连接数(redis)
     * @param roleId roleId
     */
    public synchronized Integer countUser(Long roleId){
        if(EnumConstants.authorityEnum.student.getValue().equals(roleId)){
            return (Integer) redisUtil.get(RedisConstants.ONLINE_STUDENT_COUNT);
        } else if(EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            return (Integer) redisUtil.get(RedisConstants.ONLINE_TEACHER_COUNT);
        } else if(EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
            return (Integer) redisUtil.get(RedisConstants.ONLINE_SCHOOL_MANAGER_COUNT);
        } else {
            return (Integer) redisUtil.get(RedisConstants.ONLINE_SUPER_MANAGER_COUNT);
        }
    }

    public static synchronized void cleanSession() {
        Set<Long> keySet = userSessions.keySet();
        keySet.forEach(e -> {
            Map<Long, Session> longSessionMap = userSessions.get(e);
            longSessionMap.keySet().forEach(ks -> {
                // 设置让其自动超时
                longSessionMap.get(ks).setMaxIdleTimeout(RedisConstants.FLUSH_CLEAN_SESSION_TIME);
            });
        });
    }
}
