package com.anyview.gdb.websocket;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.enums.XdbWebsocketEnum;
import com.anyview.gdb.handler.XdbWebsocketHandler;
import com.anyview.gdb.service.*;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.websocket.XDBSocketMsg;
import com.anyview.utils.JwtUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wnameless.json.unflattener.JsonUnflattener;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;

import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.getHandlerById;

/**
 * @author kyr
 * @date 2023/5/12
 */
@Slf4j
@Component
@Data
@ServerEndpoint("/websocket/{token}")
public class WebSocketServer {

    private UserInfo userInfo;

    private Long roleId;

    private Long userId;

    private Session session;

    public static XdbWebsocketHandler xdbWebsocketHandler;

    public static AccessControlService accessControlService;

    private final static ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final static AtomicLong seq = new AtomicLong();

    /**
     * 一级取角色，二级存对应用户
     */
    private static Map<Long, Map<Long, Session>> userSessions = new ConcurrentHashMap<>();

    static {
        userSessions.put(EnumConstants.authorityEnum.superManager.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.schoolManager.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.teacher.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.student.getValue(), new ConcurrentHashMap<>());
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("token") String token) {

        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        this.roleId = currentUser.getRoleId();
        this.userId = currentUser.getId();
        this.userInfo = currentUser;
        this.session = session;
        userSessions.get(roleId).put(userId, session);

        long index = seq.getAndIncrement();
        log.info("{},{} 建立连接  当前在线人数为:{}", roleId, userId, index);

    }

    @OnClose
    public void onClose() {
        log.info("角色id:{}，用户id:{}，websocket连接关闭:{}", roleId, userId, session);
        close();
        seq.decrementAndGet();
    }

    @OnError
    public void onError(Throwable error) {
        StringWriter errors = new StringWriter();
        error.printStackTrace(new PrintWriter(errors));
        log.error("'{}','{}'的websocket连接异常关闭:'{}'", userId, userInfo.getName(), session);
        log.error("WebSocket unCatchException: {}", errors);
    }

    @OnMessage
    public void onMessage(String message) {
        XDBSocketMsg xdbSocketMsg = JSON.parseObject(message, XDBSocketMsg.class);

        String token = xdbSocketMsg.getToken();
        UserInfo user = JwtUtil.getCurrentUser(token);
        if (user.isStudent() &&
                !accessControlService.isCurrentUser(user, token)) {
            sendObjectMessage(ResultDto.buildErrorMessage(406, "token已失效，请重新创建连接"));
            close();
        }

        // 心跳机制
        if (XdbWebsocketEnum.ping.getRequest().equals(xdbSocketMsg.getType())) {
            sendObjectMessage(ResultDto.buildSuccessMessage("pong"));
            return;
        }

        // 获取方法名
        String methodName = XdbWebsocketEnum.getMethodByRequest(xdbSocketMsg.getType());
        if (methodName == null) {
            sendObjectMessage(ResultDto.buildSimpleErrorMessage("传递参数结构异常"));
            return;
        }
        // 反扁平化
        if (xdbSocketMsg.getContent() != null) {
            xdbSocketMsg.setContent(JsonUnflattener.unflatten(xdbSocketMsg.getContent()));
        }
        if (xdbSocketMsg.getContent().contains("lab")) {
            methodName = "lab-" + methodName;
        }
        GdbApplicationHelper.setCurrentUserInfo(userInfo);
        ResultDto result = xdbWebsocketHandler.handle(methodName, xdbSocketMsg.getContent(), userInfo);
        GdbApplicationHelper.removeCurrentUserInfo();
        sendObjectMessage(result);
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
     * 关闭并移除当前session
     */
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

    /**
     * 释放CodeHandler资源
     */
    private void release() {
        String userInfoLogString = "ID:" + userInfo.getId() + ",姓名:" + userInfo.getName() + ",RoleId:" + userInfo.getRoleId();
        String codeHandlerID = userInfo.getRoleId() + "_" + userInfo.getId();
        CodeHandler codeHandler = getHandlerById(codeHandlerID);
        if (codeHandler != null) {
            codeHandler.cleanFiles();
            log.info("成功释放用户({})的codeHandler", userInfoLogString);
        } else {
            log.info("无需释放用户({})的codeHandler,数据已经被清除", userInfoLogString);
        }
    }


}
