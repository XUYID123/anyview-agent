package com.anyview.gdb.websocket;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.controller.CodeController;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.enums.SocketMsgEnum;
import com.anyview.gdb.service.AccessControlService;
import com.anyview.gdb.service.StudentService;
import com.anyview.gdb.utils.FileDelete;
import com.anyview.gdb.utils.Killer;
import com.anyview.gdb.utils.SpringUtil;
import com.anyview.utils.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Component;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.Map;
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
    private static final Map<String, CodeController> SESSION_ID_TO_CODE_CONTROLLER = new ConcurrentHashMap<>();


    private final StudentService studentService = (StudentService) SpringUtil.getBean("studentServiceImpl");

    public static AccessControlService accessControlService;

    private static final ScheduledExecutorService SCHEDULE_TASK_TO_LOG = Executors.newScheduledThreadPool(1);

    static {
        SCHEDULE_TASK_TO_LOG.scheduleAtFixedRate(() -> {
            StringBuilder logBuilder = new StringBuilder();
            logBuilder.append("\n---------------websocket连接报告-------------\n")
                    .append("|当前在线人数:").append(ONLINE_COUNT.get()).append("\n")
                    .append("|当前容器数量:").append(SESSION_ID_TO_CODE_CONTROLLER.size()).append("\n");


            for(CodeController codeController : SESSION_ID_TO_CODE_CONTROLLER.values()) {
                logBuilder.append(codeController.getUserMessage());
            }
            logBuilder.append("--------------------------------------------\n");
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

        UserInfo user = JwtUtil.getCurrentUser(token);
        SESSION_ID_TO_CODE_CONTROLLER.put(sessionId
                , new CodeController(sessionId, user.getName(), new Date()));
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
    public void onError(Session session, Throwable error) throws IOException {
        log.warn("sessionId:[{}]出现异常,即将作清除session处理",session.getId());

        if(session.isOpen()) {
            session.close();
        }
        log.warn("ERROR FOUND:",error);
    }


    /**
     * 实现服务器主动推送
     */
    public void sendMessage(String message,Session session) throws IOException {
        log.info("服务器向sessionId:[{}]客户端发送消息",DigestUtils.md5Hex(session.getId()));
        session.getAsyncRemote().sendText(message);
    }
    /**
     * 收到客户端消息后调用的方法
     *
     * @param message 客户端发送过来的消息*/
    @OnMessage
    public void onMessage(String message, Session session) throws
            Exception {
        //todo 需重构if-else
        SocketMsg socketMsg = JSON.parseObject(message, SocketMsg.class);
        SocketMsg socketRes=null;
        //判断账号是否已经在其他地方登陆
        String token = socketMsg.getToken();
        UserInfo user = JwtUtil.getCurrentUser(token);
        if(user.isStudent()){
            if(!accessControlService.isCurrentUser(user, token)) {
                log.warn("用户[{}]被强制登出，因该账号在其他地方登录",user.getName());
                //当前旧token的用户已经再次登陆，此token失效
                socketRes=new SocketMsg(SocketMsgEnum.ForcedToLogoutRes.getType());
                socketRes.setTimestamp(socketMsg.getTimestamp());
                sendMessage(JSON.toJSONString(socketRes),session);
            }
        }
        log.info("收到客服端sessionId为{}发来消息，消息类型为{}",
                DigestUtils.md5Hex(session.getId()),socketMsg.getType());
        SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).updateControllerUserMessage();

        if (socketMsg.getType().equals(SocketMsgEnum.InitReq.getType())) {
            socketRes = new SocketMsg(SocketMsgEnum.InitRes.getType());
//            Integer sid = JSON.toJavaObject((JSONObject) socketMsg.getContent(), InitFormat.class).getSID();
            studentService.setLogin(user.getId());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);
        }
        else if (socketMsg.getType().equals(SocketMsgEnum.DebugReq.getType())) { //调试
            DebugFormat debugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), DebugFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).startDebug(debugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.StepReq.getType())) { //下一行，跳入自定义函数
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.NextReq.getType())) { //下一行
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.QuitDebugReq.getType())) { //终止调试
            QuitDebugFormat quitDebugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), QuitDebugFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).quitDebug(quitDebugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.CompileReq.getType())) { //编译
            CompileFormat compileFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), CompileFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).compileCode(compileFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.RunGroupReq.getType())) {//成组运行
            RunFormat runFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), RunFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).runGroup(runFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ContinueReq.getType())) {   //继续调试
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ChangeBPReq.getType())) {//增删断点
            ChangeBpOrWpFormat changeBpOrWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).changeBp(changeBpOrWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFollowVariateReq.getType())) {//继续展开变量信息
            String name = (String) socketMsg.getContent();
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).getFollowVariate(name);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SetWatchPointReq.getType())) {//设置观察点
            ChangeBpOrWpFormat changeBporWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).setWatchPoint(changeBporWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SaveCodeReq.getType())) {//保存学生答案
            SaveCodeFormat saveCodeFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), SaveCodeFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).saveStudentCode(saveCodeFormat.getEID(), saveCodeFormat.getStudentCode());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetErrorOrderReq.getType())) {//获取错误数据集
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).getErrorOrder(eId);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.HandleOrderReq.getType())) {//启用或禁用错误数据组
            HandleErrorOrderFormat handleErrorOrderFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), HandleErrorOrderFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).handleErrorOrder(handleErrorOrderFormat.getOrder(),
                    handleErrorOrderFormat.getAction(), handleErrorOrderFormat.getEID());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFirstPastCodeReq.getType())) {//获取第一次通过代码
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).getPastCode(eId, 0);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetLastPastCodeReq.getType())) {//获取上一次通过代码
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).getPastCode(eId, 1);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);
        }
        else if (socketMsg.getType().equals(SocketMsgEnum.GetBreakpointsReq.getType())) {//获取断点
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).getBreakpoints(eId);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        }
        else if (socketMsg.getType().equals(SocketMsgEnum.InterruptCompReq.getType())) {//终止编译
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).interruptCompile(eId);
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptRunReq.getType())) {//终止运行
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).interruptRun(eId);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ExeInputReq.getType())) {//程序输入
            ExeInputFormat exeInputFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ExeInputFormat.class);
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).exeInput(exeInputFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptInputReq.getType())) {//终止程序输入
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = SESSION_ID_TO_CODE_CONTROLLER.get(DigestUtils.md5Hex(session.getId())).interruptInput(eId);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.HeartBeatReq.getType())) {
            //心跳包请求
            doNothing();
        }
    }

    private void callback(Session session) {
        //删除目录
        String sessionId = DigestUtils.md5Hex(session.getId());
        log.info("session id:[{}]正在删除对应数据，并即将关闭session",sessionId);
        //文件夹形式存储一道题目的所有文件
        String path = "/var/my_anyview1/linux_any/" + sessionId;
        File filePath = new File(path);
        if (filePath.exists()) {
            FileDelete.removeDir(filePath);
            log.info("session id:[{}]删除目录完毕",session.getId());
        }
        Killer.KILLER_THREAD_POOL.submit(new Killer(sessionId));

        SESSION_ID_TO_CODE_CONTROLLER.remove(sessionId);

        log.info("session id:[{}]删除相关数据完毕",sessionId);
    }

    private void doNothing() {
        log.info("心跳检测");
    }


}
