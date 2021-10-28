package com.anyview.exam.websocket;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.dto.UserInfo;
import com.anyview.exam.controller.WebsocketController;
import com.anyview.utils.JwtUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.ExpiredJwtException;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @Author CZM
 * @create 2020/11/1
 */
@Slf4j
@Component
@Data
@ServerEndpoint("/websocket/{token}")
public class WebsocketServer {

    private static WebsocketController websocketController;
    private final static ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public void setWebsocketController(WebsocketController websocketController) {
        WebsocketServer.websocketController = websocketController;
    }

    private Long roleId;
    private Long userId;
    private Session session;

    /**
     * 一级取角色，二级存对应用户
     */
    private static Map<Long, Map<Long, Session>> userSessions = new ConcurrentHashMap<>();

    static {
        userSessions.put(EnumConstants.authorityEnum.schoolManager.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.teacher.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.student.getValue(), new ConcurrentHashMap<>());
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);

        this.roleId = currentUser.getRoleId();
        this.userId = currentUser.getId();
        this.session = session;
        log.info("{},{} 建立连接", roleId, userId);
        userSessions.get(roleId).put(userId, session);
        log.info("---管理员websocket连接数---{}",userSessions.get(EnumConstants.authorityEnum.schoolManager
                .getValue()).values().size());
        log.info("---教 师websocket连接数---{}",userSessions.get(EnumConstants.authorityEnum.teacher
                .getValue()).values().size());
        log.info("---学 生websocket连接数---{}",userSessions.get(EnumConstants.authorityEnum.student
                .getValue()).values().size());
    }

    @OnClose
    public void onClose() throws IOException {
        log.info("角色id；{}，用户id：{}，websocket连接关闭：{}",roleId, userId, session);
        close();
    }

    @OnError
    public void OnError(Throwable error) {
        log.error("websocket异常关闭：{}, error {}",session, error);
        close();
    }

    @OnMessage
    public void OnMessage(String message) throws IOException {
        log.info("{} 发来消息：{}", session, message);
        websocketController.dealwithMessage(message, this);

    }

    private void close() {
        if (session != null) {
            userSessions.get(roleId).remove(userId);
            try {
                session.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void sendStringMessage(String message) {
        try {
            log.info("发送消息到客户端----roleId->{}----userId->{}",roleId,userId);
            userSessions.get(roleId).get(userId).getBasicRemote().sendText(message);
        } catch (IOException e) {
            log.error("websocket发送消:{} 失败,{}",message, e.getMessage());
        }
    }

    public void sendObjectMessgae(Object message) {
        try {
            sendStringMessage(objectMapper.writeValueAsString(message));
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    /**
     * 推送给指定用户
     * @param message
     * @param roleId
     * @param userId
     */
    public static void sendObjectMessgae(Object message, Long roleId, Long userId) {
        try {
            if(userSessions.get(roleId).get(userId) != null) {
                log.info("发送消息到客户端----roleId->{}----userId->{}",roleId,userId);
                userSessions.get(roleId).get(userId).getBasicRemote().sendText(new ObjectMapper().writeValueAsString(message));
            }else{
                log.info("客户端----roleId->{}----userId->{}的session不存在该服务器端",roleId,userId);
            }
        } catch (IOException e) {
            log.error("websocket发送消:{} 失败,{}",message, e.getMessage());
        }

    }


}
