package com.anyview.websocket.server;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.SocketMsg;
import com.anyview.dto.UserInfo;
import com.anyview.utils.JwtUtil;
import com.anyview.websocket.annotation.MessageType;
import com.anyview.websocket.constants.RedisConstants;
import com.anyview.websocket.service.AccessControlService;
import com.anyview.websocket.service.ExamFeignService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;


import com.anyview.websocket.handler.WebSocketMessageHandler;
import org.springframework.util.ReflectionUtils;



/**
 * @author linjz
 */
@Slf4j
@Component
@Data
@ServerEndpoint("/websocket/{token}")
public class WebSocketServer {

    private final static ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private Long roleId;

    private Long userId;

    private Session session;

    /**
     * 一级取角色，二级存对应用户
     */
    private static Map<Long, Map<Long, Session>> userSessions = new ConcurrentHashMap<>();

    private static Map<Integer, Method> methodMap = new HashMap<>();


    public static WebSocketMessageHandler WebSocketMessageHandler;


    public static AccessControlService accessControlService;

    @Resource
    private ExamFeignService examFeignService;


    static {
        userSessions.put(EnumConstants.authorityEnum.superManager.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.schoolManager.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.teacher.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.student.getValue(), new ConcurrentHashMap<>());

        // 初始化methodMap
        Method[] methods = ReflectionUtils.getDeclaredMethods(WebSocketMessageHandler.class);

        for (Method method : methods) {
            if (method.getAnnotation(MessageType.class) != null) {
                methodMap.put(method.getAnnotation(MessageType.class).type(), method);
            }
        }
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);

        this.roleId = currentUser.getRoleId();
        this.userId = currentUser.getId();
        this.session = session;
        log.info("角色id:{}，用户id:{} 建立连接", roleId, userId);
        userSessions.get(roleId).put(userId, session);
        session.setMaxIdleTimeout(RedisConstants.FLUSH_CLEAN_SESSION_TIME);

        // 学生上线，学生状态改变及给教师端发对应信息
        if (EnumConstants.authorityEnum.student.getValue().equals(roleId)) {
            SocketMsg<?> socketMsg = new SocketMsg<>();
            socketMsg.setType(ExamplanEnum.ExamSocketMsgType.studentOnLine.getType());
            Method method = methodMap.get(ExamplanEnum.ExamSocketMsgType.studentStatusChange.getType());
            if (method != null) {
                ReflectionUtils.invokeMethod(method, WebSocketMessageHandler, socketMsg, this);
            }
        }


        log.info("---超  管websocket连接数---{}", countUser(EnumConstants.authorityEnum.superManager.getValue()));
        log.info("---管理员websocket连接数---{}", countUser(EnumConstants.authorityEnum.schoolManager.getValue()));
        log.info("---教  师websocket连接数---{}", countUser(EnumConstants.authorityEnum.teacher.getValue()));
        log.info("---学  生websocket连接数---{}", countUser(EnumConstants.authorityEnum.student.getValue()));
    }

    @OnClose
    public void onClose() {
        log.info("角色id:{}，用户id:{}，websocket连接关闭:{}", roleId, userId, session);

        close();

        // 学生下线，学生状态改变及向教师发送对应信息
        if (EnumConstants.authorityEnum.student.getValue().equals(roleId)) {
            SocketMsg<?> socketMsg = new SocketMsg<>();
            socketMsg.setType(ExamplanEnum.ExamSocketMsgType.studentOffLine.getType());
            Method method = methodMap.get(ExamplanEnum.ExamSocketMsgType.studentStatusChange.getType());
            if (method != null) {
                ReflectionUtils.invokeMethod(method, WebSocketMessageHandler, socketMsg, this);
            }
        }
    }

    @OnError
    public void onError(Throwable error) {
        log.error("角色id:{}，用户id:{},websocket异常关闭:'{}', errorMessage:'{}', cause:'{}'", roleId,userId,session, error.getMessage(), error.getCause());
        // 学生 断网下线，当作正常下线一般也向教师发送信息
    }



    /**
     * 移除session和断开session连接
     */
    private void close() {
        if (session != null) {
            userSessions.get(roleId).remove(userId);
            try {
                session.close();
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
     *
     * @param userId 用户id
     * @param roleId 角色id
     */
    public static void expTimeToCloseOneSession(Long userId, Long roleId) {
        // 若不是学生用户则不管
        if (!EnumConstants.authorityEnum.student.getValue().equals(roleId)) {
            return;
        }
        Session expSession = userSessions.get(roleId).get(userId);
        WebSocketServer websocketServer = new WebSocketServer();
        websocketServer.setUserId(userId);
        websocketServer.setRoleId(roleId);
        // 不在当前服务端
        if (expSession == null) {
            return;
        }
        log.warn("用户id:{}，角色id:{}, 在同一页面停滞时间过长", userId, roleId);
        Method method = methodMap.get(ExamplanEnum.ExamSocketMsgType.expTokenLive.getType());
        if (method != null) {
            ReflectionUtils.invokeMethod(method, WebSocketMessageHandler, null, websocketServer);
        }

    }

    public void sendStringMessage(String message) {
        try {
            log.info("发送消息到客户端----roleId->{}----userId->{}", roleId, userId);
            // 防止空指针
            if (message == null) {
                return;
            }
            if (userSessions.get(roleId).get(userId) != null) {
                userSessions.get(roleId).get(userId).getBasicRemote().sendText(message);
            }
        } catch (IOException e) {
            log.error("websocket发送消息:{} 失败,{}", message, e.getMessage());
        }
    }

    public void sendObjectMessage(Object message) {
        try {
            sendStringMessage(OBJECT_MAPPER.writeValueAsString(message));
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    /**
     * 推送给指定用户
     */
    public static void sendObjectMessage(Object message, Long roleId, Long userId) {
        try {
            if (userSessions.get(roleId).get(userId) != null) {
                log.info("发送消息到客户端----roleId->{}----userId->{}", roleId, userId);
                userSessions.get(roleId).get(userId).getBasicRemote().sendText(OBJECT_MAPPER.writeValueAsString(message));
            } else {
                log.info("客户端----roleId->{}----userId->{}的session不存在该服务器端", roleId, userId);
            }
        } catch (IOException e) {
            log.error("websocket发送消息:{} 失败,{}", message, e.getMessage());
        }
    }

    /**
     * DONE: 计算连接数
     *
     * @param roleId roleId
     */
    public static synchronized Integer countUser(Long roleId) {
        return userSessions.get(roleId).size();
    }

    /**
     * 获取所有连接数
     * @return 所有连接数
     */
    public static synchronized Integer count() {
        int cnt = 0;
        for (Long aLong : userSessions.keySet()) {
            cnt += userSessions.get(aLong).size();
        }
        return cnt;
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



    @OnMessage
    public void onMessage(String message) throws IOException {
        log.info("角色id:{}，用户id:{}客户端{} 发来消息：{}", roleId, userId,session, message);
       // 判断账号是否已经在其他地方登陆，从客户端发来的消息中取出token，然后比对redis缓存的时间和token签名时间来判断此token是否失效
        SocketMsg<?> socketMsg = JSON.parseObject(message, SocketMsg.class);
        String token = socketMsg.getToken();
        UserInfo user = JwtUtil.getCurrentUser(token);
        if (user.isStudent() &&
                !accessControlService
                        .isCurrentUser(user, JwtUtil.getIssuedAt(JwtUtil.getBody(token)).getTime())) {
            log.warn("用户{}被强制登出，因该账号在其他地方登录", user.getName());
            //当前用户已经再次登陆，此token失效
            session.close();
            return;
        }

        if (ExamplanEnum.ExamSocketMsgType.receivedSuccessfully.getType().equals(socketMsg.getType())) {
            return;
        }

        // 心跳包刷新空闲时间(重新开始计时)
        // 心跳包是由客户端向服务端发送的
        if (ExamplanEnum.ExamSocketMsgType.heartBeatReq.getType().equals(socketMsg.getType())) {
            this.session.setMaxIdleTimeout(RedisConstants.TOKEN_LIVE_TIME);
        }

        // 用户有行动，刷新一下数据库和缓存（非心跳请求都是用户行动，若一直是心跳请求说明用户长期不行动，需要进行对应操作了）
        if (user.isStudent() && !ExamplanEnum.ExamSocketMsgType.heartBeatReq.getType().equals(socketMsg.getType())) {
            Method method = methodMap.get(ExamplanEnum.ExamSocketMsgType.flushTokenLive.getType());
            if (method != null) {
                ReflectionUtils.invokeMethod(method, WebSocketMessageHandler, socketMsg, this);
            }
        }

        Method method = methodMap.get(socketMsg.getType());
        if (method != null) {
            ReflectionUtils.invokeMethod(method, WebSocketMessageHandler, socketMsg, this);
            return;
        }

        // 如果程序可以执行到这里，说明是得由其他模块来处理消息，将消息推送给其他模块
        if(examFeignService.handleMessage(socketMsg)){
            return;
        }

        //未定义消息，错误
        this.sendObjectMessage(SocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.unknownRequest.getType(), socketMsg.getTimestamp()));
    }


}
