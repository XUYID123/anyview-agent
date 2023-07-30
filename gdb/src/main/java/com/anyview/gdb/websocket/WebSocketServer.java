package com.anyview.gdb.websocket;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.constant.XdbWebsocketEnum;
import com.anyview.gdb.service.*;
import com.anyview.gdb.service.impl.CodeServiceImpl;
import com.anyview.gdb.service.impl.DebugServiceImpl;
import com.anyview.gdb.service.impl.LabCodeServiceImpl;
import com.anyview.gdb.service.impl.LabDebugServiceImpl;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.lab.InitInfo;
import com.anyview.gdb.utils.debugger.core.dto.websocket.XDBSocketMsg;
import com.anyview.utils.JwtUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wnameless.json.unflattener.JsonUnflattener;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.createCodeHandlerIdOfCurrentUser;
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

    private Integer workType;

    private Integer languageId;

    private Session session;


    public static CodeService codeService;

    @Autowired
    public void setCodeService(CodeService codeService) {
        WebSocketServer.codeService = codeService;
    }

    public static DebugService debugService;

    @Autowired
    public void setDebugService(DebugService debugService) {
        WebSocketServer.debugService = debugService;
    }

    public static LabCodeService labCodeService;

    @Autowired
    public void setLabCodeService(LabCodeService labCodeService) {
        WebSocketServer.labCodeService = labCodeService;
    }


    public static LabDebugService labDebugService;

    @Autowired
    public void setLabDebugService(LabDebugService labDebugService) {
        WebSocketServer.labDebugService = labDebugService;
    }

    public static AccessControlService accessControlService;

    @Autowired
    public void setAccessControlService(AccessControlService accessControlService) {
        WebSocketServer.accessControlService = accessControlService;
    }

    private final static ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    // CodeService和DebugService中的Method对象
    private static Map<String, Method> OjMethodMap = new HashMap<>();

    // LabCodeService和LabDebugService中的Method对象
    private static Map<String, Method> LabMethodMap = new HashMap<>();

    /**
     * 一级取角色，二级存对应用户
     */
    private static Map<Long, Map<Long, Session>> userSessions = new ConcurrentHashMap<>();

    static {
        userSessions.put(EnumConstants.authorityEnum.superManager.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.schoolManager.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.teacher.getValue(), new ConcurrentHashMap<>());
        userSessions.put(EnumConstants.authorityEnum.student.getValue(), new ConcurrentHashMap<>());

        Arrays.stream(ReflectionUtils.getDeclaredMethods(CodeServiceImpl.class)).forEach((Method m) -> OjMethodMap.put(m.getName(), m));
        Arrays.stream(ReflectionUtils.getDeclaredMethods(DebugServiceImpl.class)).forEach((Method m) -> OjMethodMap.put(m.getName(), m));
        Arrays.stream(ReflectionUtils.getDeclaredMethods(LabCodeServiceImpl.class)).forEach((Method m) -> LabMethodMap.put(m.getName(), m));
        Arrays.stream(ReflectionUtils.getDeclaredMethods(LabDebugServiceImpl.class)).forEach((Method m) -> LabMethodMap.put(m.getName(), m));
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("token") String token) {

        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        this.roleId = currentUser.getRoleId();
        this.userId = currentUser.getId();
        this.userInfo = currentUser;
        this.session = session;

        userSessions.get(roleId).put(userId, session);
        log.info("{},{} 建立连接", roleId, userId);

    }

    @OnClose
    public void onClose() {
        GdbApplicationHelper.setCurrentUserInfo(userInfo);
        log.info("角色id:{}，用户id:{}，websocket连接关闭:{}", roleId, userId, session);
        close();
        release();
        GdbApplicationHelper.removeCurrentUserInfo();
    }

    @OnError
    public void onError(Throwable error) {
        GdbApplicationHelper.setCurrentUserInfo(userInfo);
        StringWriter errors = new StringWriter();
        error.printStackTrace(new PrintWriter(errors));
        log.error("'{}','{}'的websocket连接异常关闭:'{}'", userId, userInfo.getName(), session);

        log.error("WebSocket unCatchException: {}", errors);
        release();
        GdbApplicationHelper.removeCurrentUserInfo();
    }

    @OnMessage
    public void onMessage(String message) {
        GdbApplicationHelper.setCurrentUserInfo(userInfo);
        ResultDto<?> result = null;


        XDBSocketMsg xdbSocketMsg = JSON.parseObject(message, XDBSocketMsg.class);
        // 反扁平化
        if (xdbSocketMsg.getContent() != null) {
            xdbSocketMsg.setContent(JsonUnflattener.unflatten(xdbSocketMsg.getContent()));
        }

        if (xdbSocketMsg == null) {
            sendObjectMessage(ResultDto.buildSimpleErrorMessage("传递参数结构异常"));
            GdbApplicationHelper.removeCurrentUserInfo();
            return;
        }

        String token = xdbSocketMsg.getToken();
        if (token == null) {
            sendObjectMessage(ResultDto.buildErrorMessage(401, "缺少token"));
            GdbApplicationHelper.removeCurrentUserInfo();
            return;
        }
        UserInfo user = JwtUtil.getCurrentUser(token);
        if (user.isStudent() &&
                !accessControlService.isCurrentUser(user, token)) {
            sendObjectMessage(ResultDto.buildErrorMessage(406, "token已失效，请重新创建连接"));
            GdbApplicationHelper.removeCurrentUserInfo();
            close();
        }

        // 心跳机制
        if (XdbWebsocketEnum.ping.getRequest().equals(xdbSocketMsg.getType())) {
            sendObjectMessage(ResultDto.buildSuccessMessage("pong"));
            GdbApplicationHelper.removeCurrentUserInfo();
            return;
        }

        // 初始化CodeHandler
        if (XdbWebsocketEnum.init.getRequest().equals(xdbSocketMsg.getType())) {
            InitInfo initInfo = JSON.parseObject(xdbSocketMsg.getContent(), InitInfo.class);
            this.workType = initInfo.getWorkType();
            this.languageId = initInfo.getLanguageId();
            ResultDto<?> resultDto = codeService.executeInitDebugger(initInfo);
            sendObjectMessage(resultDto);
            GdbApplicationHelper.removeCurrentUserInfo();
            return;
        }

        // 获取方法名
        String methodName = XdbWebsocketEnum.valueOf(xdbSocketMsg.getType()).getMethod();
        if (methodName == null) {
            sendObjectMessage(ResultDto.buildSimpleErrorMessage("传递参数结构异常"));
            GdbApplicationHelper.removeCurrentUserInfo();
            return;
        }
        // OJ题
        if (workType.equals(1)) {
            // 根据方法名获取method对象
            Method method = OjMethodMap.get(methodName);
            // 获取方法参数类型
            Class<?> parameterType = method.getParameterTypes()[0];
            // 根据方法参数类型将json字符串转换成java对象
            Object parameter = JSON.parseObject(xdbSocketMsg.getContent(), parameterType);
            // CodeService中的方法
            if (method.getDeclaringClass().equals(CodeServiceImpl.class)) {
                log.info("用户{}请求{}", userId, methodName);
                result = (ResultDto<?>) ReflectionUtils.invokeMethod(method, codeService, parameter);
            }
            // DebugService中的方法
            else if (method.getDeclaringClass().equals(DebugServiceImpl.class)) {
                log.info("用户{}请求{}", userId, methodName);
                result = (ResultDto<?>) ReflectionUtils.invokeMethod(method, debugService, parameter);
            }
        }
        // 实验题
        else if (workType.equals(0)) {
            // 根据方法名获取method对象
            Method method = LabMethodMap.get(methodName);
            // 获取方法参数类型
            Class<?> parameterType = method.getParameterTypes()[0];
            // 根据方法参数类型将json字符串转换成java对象
            Object parameter = JSON.parseObject(xdbSocketMsg.getContent(), parameterType);
            // CodeService中的方法
            if (method.getDeclaringClass().equals(LabCodeServiceImpl.class)) {
                log.info("用户{}请求{}", userId, methodName);
                result = (ResultDto<?>) ReflectionUtils.invokeMethod(method, labCodeService, parameter);
            }
            // DebugService中的方法
            else if (method.getDeclaringClass().equals(LabDebugServiceImpl.class)) {
                log.info("用户{}请求{}", userId, methodName);
                result = (ResultDto<?>) ReflectionUtils.invokeMethod(method, labDebugService, parameter);
            }
        }
        sendObjectMessage(result);
        GdbApplicationHelper.removeCurrentUserInfo();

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
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (codeHandler != null) {
            codeHandler.cleanFiles();
            log.info("成功释放用户({})的codeHandler", userInfoLogString);
        } else {
            log.info("无需释放用户({})的codeHandler,数据已经被清除", userInfoLogString);
        }
    }


}
