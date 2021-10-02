package com.anyview.gdb.websocket;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.controller.CodeController;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.enums.SocketMsgEnum;
import com.anyview.gdb.service.AccessControlService;
import com.anyview.gdb.service.StudentService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Component;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.time.LocalTime;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author ouenhai
 * @Maintainer lrd cjf
 */
@Slf4j(topic = "websocket")
@ServerEndpoint(value = "/websocket/{token}")
@Component
public class WebsocketEndpoint  {
    /**静态变量，用来记录当前在线连接数,线程安全的 */
    private static final AtomicInteger ONLINE_COUNT = new AtomicInteger(0);

    /** 存放所有客户端对应的codeController */
    private static final Map<String, CodeControllerHelper> SESSION_ID_TO_CODE_CONTROLLER = new ConcurrentHashMap<>();

    public static  StudentService studentService;

    public static AccessControlService accessControlService;

    private static final ScheduledExecutorService SCHEDULE_TASK_TO_LOG = Executors.newScheduledThreadPool(1);

    static {
        SCHEDULE_TASK_TO_LOG.scheduleAtFixedRate(() -> {
            StringBuilder logBuilder = new StringBuilder();
            int size = SESSION_ID_TO_CODE_CONTROLLER.size();
            logBuilder.append("\n---------------websocket连接报告-------------\n")
                    .append("|当前在线人数:").append(ONLINE_COUNT.get()).append("\n")
                    .append("|当前容器数量:").append(size).append("\n");
            int wasteNum = 0;
            int outDated = 0;

            LocalTime now = LocalTime.now();
            for(CodeControllerHelper helper : SESSION_ID_TO_CODE_CONTROLLER.values()) {
                if (!accessControlService.isCurrentUser(helper.getUserInfo(),helper.getToken())) {
                    wasteNum++;
                    logBuilder.append("waste：").append(helper.getMessage());
                } else if (helper.getLastUsedTime().plusMinutes(5).isBefore(now)) {
                    outDated++;
                    logBuilder.append("outdated：").append(helper.getMessage());
                }

            }
            logBuilder.append("数据总个数:[").append(size).append("],无效个数:[").append(wasteNum)
                    .append("],疑似超时个数:").append(outDated);
            logBuilder.append("\n---------------------------------------------\n");
            log.info(logBuilder.toString());
        },2, 2, TimeUnit.MINUTES);
    }



    /**
     * 连接建立成功调用的方法
     */
    @OnOpen
    public void onOpen(Session session, @PathParam("token") String token)  {
        String sessionId =  DigestUtils.md5Hex(session.getId());
        log.info("有新连接加入,sessionId为{},当前在线人数为{}",sessionId , ONLINE_COUNT.incrementAndGet());

        SESSION_ID_TO_CODE_CONTROLLER.put(sessionId
            , new CodeControllerHelper(session, new CodeController(sessionId), token));
    }

    /**
     * 连接关闭调用的方法
     */
    @OnClose
    public void onClose(Session session) {
        callback(session);
        log.info("连接完成退出,当前连接数{}",ONLINE_COUNT.decrementAndGet());
    }
    /**
     * 出现错误
     * @param session
     * @param error
     */
    @OnError
    public void onError(Session session, Throwable error) {
        log.warn("sessionId:[{}]出现异常,即将作清除session处理",session.getId());
        log.warn("websocket消息发送出现异常:",error);

        try {
            session.close();
        } catch (IOException e) {
            log.warn("关闭session出现异常:",e);
            callback(session);
            log.info("异常处理完毕,当前连接数{}",ONLINE_COUNT.decrementAndGet());
        }
    }


    /**
     * 实现服务器主动推送
     */
    public void sendMessage(String message,Session session) {
        log.info("服务器向sessionId:[{}]客户端发送消息",DigestUtils.md5Hex(session.getId()));
        session.getAsyncRemote().sendText(message);
    }
    /**
     * 收到客户端消息后调用的方法
     *
     * @param message 客户端发送过来的消息*/
    @OnMessage
    public void onMessage(String message, Session session) throws Exception {
        //todo 需重构if-else
        CodeControllerHelper codeControllerProxy = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId()));
        SocketMsg<?> socketMessage = JSON.parseObject(message, SocketMsg.class);
        SocketMsg<?> socketResponse = null;
        //判断账号是否已经在其他地方登陆
        String token = socketMessage.getToken();

        UserInfo user = codeControllerProxy.getUserInfo();

        if(user.isStudent() && !accessControlService.isCurrentUser(user, token)) {
                log.info("用户[{}]被强制登出，因该账号在其他地方登录",user.getName());
                //当前旧token的用户已经再次登陆，此token失效
                socketResponse = new SocketMsg<>(SocketMsgEnum.ForcedToLogoutRes.getType());
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                if (session.isOpen()) {
                    sendMessage(JSON.toJSONString(socketResponse),session);
                }
        }else {
            log.info("收到客户端sessionId为{}发来消息，消息类型为{}",
                    DigestUtils.md5Hex(session.getId()),socketMessage.getType());

            CodeController codeController = codeControllerProxy.getCodeController();
            codeControllerProxy.updateMessage();

            if (socketMessage.getType().equals(SocketMsgEnum.InitReq.getType())) {
                socketResponse = new SocketMsg<>(SocketMsgEnum.InitRes.getType());
                studentService.setLogin(user.getId());
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);
            }
            else if (socketMessage.getType().equals(SocketMsgEnum.DebugReq.getType())) {
                //调试
                DebugFormat debugFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), DebugFormat.class);
                socketResponse = codeController.startDebug(debugFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.StepReq.getType())) {
                //下一行，跳入自定义函数
                NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), NextStepFormat.class);
                socketResponse = codeController.nextStep(nextStepFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.NextReq.getType())) {
                //下一行
                NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), NextStepFormat.class);
                socketResponse = codeController.nextStep(nextStepFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.QuitDebugReq.getType())) {
                //终止调试
                QuitDebugFormat quitDebugFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), QuitDebugFormat.class);
                socketResponse = codeController.quitDebug(quitDebugFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.CompileReq.getType())) {
                //编译
                CompileFormat compileFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), CompileFormat.class);
                socketResponse = codeController.compileCode(compileFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.RunGroupReq.getType())) {
                //成组运行
                RunFormat runFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), RunFormat.class);
                socketResponse = codeController.runGroup(runFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.ContinueReq.getType())) {
                //继续调试
                NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), NextStepFormat.class);
                socketResponse = codeController.nextStep(nextStepFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.ChangeBPReq.getType())) {
                //增删断点
                ChangeBpOrWpFormat changeBpOrWpFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), ChangeBpOrWpFormat.class);
                socketResponse = codeController.changeBp(changeBpOrWpFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.GetFollowVariateReq.getType())) {
                //继续展开变量信息
                String name = (String) socketMessage.getContent();
                socketResponse = codeController.getFollowVariate(name);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.SetWatchPointReq.getType())) {
                //设置观察点
                ChangeBpOrWpFormat changeBporWpFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), ChangeBpOrWpFormat.class);
                socketResponse = codeController.setWatchPoint(changeBporWpFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.SaveCodeReq.getType())) {
                //保存学生答案
                SaveCodeFormat saveCodeFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), SaveCodeFormat.class);
                socketResponse = codeController.saveStudentCode(saveCodeFormat.getEID(), saveCodeFormat.getStudentCode());
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.GetErrorOrderReq.getType())) {
                //获取错误数据集
                Integer eId = JSON.toJavaObject((JSONObject) socketMessage.getContent(), EID.class).getEID();
                socketResponse = codeController.getErrorOrder(eId);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.HandleOrderReq.getType())) {
                //启用或禁用错误数据组
                HandleErrorOrderFormat handleErrorOrderFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), HandleErrorOrderFormat.class);
                socketResponse = codeController.handleErrorOrder(handleErrorOrderFormat.getOrder(),
                        handleErrorOrderFormat.getAction(), handleErrorOrderFormat.getEID());
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.GetFirstPastCodeReq.getType())) {
                //获取第一次通过代码
                Integer eId = JSON.toJavaObject((JSONObject) socketMessage.getContent(), EID.class).getEID();
                socketResponse = codeController.getPastCode(eId, 0);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.GetLastPastCodeReq.getType())) {
                //获取上一次通过代码
                Integer eId = JSON.toJavaObject((JSONObject) socketMessage.getContent(), EID.class).getEID();
                socketResponse = codeController.getPastCode(eId, 1);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);
            }
            else if (socketMessage.getType().equals(SocketMsgEnum.GetBreakpointsReq.getType())) {
                //获取断点
                Integer eId = JSON.toJavaObject((JSONObject) socketMessage.getContent(), EID.class).getEID();
                socketResponse = codeController.getBreakpoints(eId);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            }
            else if (socketMessage.getType().equals(SocketMsgEnum.InterruptCompReq.getType())) {
                //终止编译
                Integer eId = JSON.toJavaObject((JSONObject) socketMessage.getContent(), EID.class).getEID();
                socketResponse = codeController.interruptCompile(eId);
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.InterruptRunReq.getType())) {
                //终止运行
                Integer eId = JSON.toJavaObject((JSONObject) socketMessage.getContent(), EID.class).getEID();
                socketResponse = codeController.interruptRun(eId);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.ExeInputReq.getType())) {
                //程序输入
                ExeInputFormat exeInputFormat = JSON.toJavaObject((JSONObject) socketMessage.getContent(), ExeInputFormat.class);
                socketResponse = codeController.exeInput(exeInputFormat);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.InterruptInputReq.getType())) {
                //终止程序输入
                Integer eId = JSON.toJavaObject((JSONObject) socketMessage.getContent(), EID.class).getEID();
                socketResponse = codeController.interruptInput(eId);
                socketResponse.setTimestamp(socketMessage.getTimestamp());
                sendMessage(JSON.toJSONString(socketResponse),session);

            } else if (socketMessage.getType().equals(SocketMsgEnum.HeartBeatReq.getType())) {
                //心跳包请求
                doNothing();
            }
        }


    }

    private void callback(Session session) {
        //删除目录
        String sessionId = DigestUtils.md5Hex(session.getId());
        CodeControllerHelper codeControllerProxy = SESSION_ID_TO_CODE_CONTROLLER.remove(sessionId);
        if(Objects.isNull(codeControllerProxy)) {
            log.error("!!!!----删除sessionId为[{}],原id为[{}]的CodeController失败----!!!!",sessionId,session.getId());
        } else {
            codeControllerProxy.clean();
        }
    }

    private void doNothing() {
        log.info("心跳检测");
    }


}
