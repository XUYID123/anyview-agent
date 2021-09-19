package com.anyview.gdb.websocket;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.ResultCodeEnum;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.websocket.*;
import javax.websocket.server.ServerEndpoint;
import java.io.File;
import java.io.IOException;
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
    private static final Map<String, CodeController> CODE_CONTROLLER_GROUP = new ConcurrentHashMap<>();

    public static final Map<String, Integer> SESSION_ID_STUDENT_ID_MAP = new ConcurrentHashMap<>();

    public static final Map<Integer, Session> STUDENT_ID_SESSION_MAP = new ConcurrentHashMap<>();

    private final StudentService studentService = (StudentService) SpringUtil.getBean("studentServiceImpl");

    @Autowired
    private AccessControlService accessControlService;

    /**
     * 连接建立成功调用的方法
     */
    @OnOpen
    public void onOpen(Session session)  {
        logContainer();

        String sessionId =  DigestUtils.md5Hex(session.getId());
        Integer count= ONLINE_COUNT.incrementAndGet();
        log.info("有新连接加入！sessionId为{},当前在线人数为{}",sessionId ,count);
        CODE_CONTROLLER_GROUP.put(sessionId, new CodeController(sessionId));
    }

    /**
     * 连接关闭调用的方法
     */
    @OnClose
    public void onClose(Session session) {
        logContainer();
        callback(session);
        log.info("连接完成退出,当前连接数{}",ONLINE_COUNT.decrementAndGet());
        logContainer();
        log.info(STUDENT_ID_SESSION_MAP.keySet().toString());
    }
    /**
     * 出现错误
     * @param session
     * @param error
     */
    @OnError
    public void onError(Session session, Throwable error) throws IOException {
        logContainer();

        log.warn("sessionId:{}出现异常,即将作清除session处理",session.getId());
        String sessionId=DigestUtils.md5Hex(session.getId());
        if(SESSION_ID_STUDENT_ID_MAP.containsKey(sessionId)) {
            SESSION_ID_STUDENT_ID_MAP.remove(sessionId);
            //在线数减1
            log.warn("sessionId为{}的连接出现错误！当前在线人数为{}",sessionId, ONLINE_COUNT.decrementAndGet());
        } else {
            log.warn("未能找到[SESSION_ID_STUDENT_ID_MAP]key为{}的sessionId", sessionId);
        }
        CODE_CONTROLLER_GROUP.remove(sessionId);
        session.close();
        log.warn(error.getMessage());
        logContainer();
    }

    public void logContainer() {
        //todo 改成切面方法
        log.info("当前容器数据[CODE_CONTROLLER_GROUP]:{},[SESSION_ID_STUDENT_ID_MAP]:{},[STUDENT_ID_SESSION_MAP]:{}",
                CODE_CONTROLLER_GROUP.size(), SESSION_ID_STUDENT_ID_MAP.size(), STUDENT_ID_SESSION_MAP.size());
    }
    /**
     * 实现服务器主动推送
     */
    public void sendMessage(String message,Session session) throws IOException {
        log.info("服务器发送消息给sessionId为{}的客服端",DigestUtils.md5Hex(session.getId()));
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
                log.warn("用户{}被强制登出，因该账号在其他地方登录",user.getName());
                //当前旧token的用户已经再次登陆，此token失效
                socketRes=new SocketMsg(SocketMsgEnum.ForcedToLogoutRes.getType());
                socketRes.setTimestamp(socketMsg.getTimestamp());
                sendMessage(JSON.toJSONString(socketRes),session);
            }
        }
        if(socketMsg.getType().equals(SocketMsgEnum.CompileReq.getType())) {
            log.info("收到客服端sessionId为{}发来消息{}，消息类型为{}",
                    DigestUtils.md5Hex(session.getId()),"题目内容已省略...",socketMsg.getType());
        } else {
            log.info("收到客服端sessionId为{}发来消息{}，消息类型为{}",
                    DigestUtils.md5Hex(session.getId()),message,socketMsg.getType());
        }
        if (socketMsg.getType().equals(SocketMsgEnum.InitReq.getType())) {
            socketRes = new SocketMsg(SocketMsgEnum.InitRes.getType());
            Integer sid = JSON.toJavaObject((JSONObject) socketMsg.getContent(), InitFormat.class).getSID();
            String id = DigestUtils.md5Hex(session.getId());
            // 删除该sid已存在的channel
            destroySameStuChannel(sid);
            // 存入<sid, channel>映射
            STUDENT_ID_SESSION_MAP.put(sid, session);
            SESSION_ID_STUDENT_ID_MAP.put(id, sid);
            studentService.setLogin(sid);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);
            logContainer();
        }
        else if (socketMsg.getType().equals(SocketMsgEnum.DebugReq.getType())) { //调试
            DebugFormat debugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), DebugFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).startDebug(debugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.StepReq.getType())) { //下一行，跳入自定义函数
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.NextReq.getType())) { //下一行
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.QuitDebugReq.getType())) { //终止调试
            QuitDebugFormat quitDebugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), QuitDebugFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).quitDebug(quitDebugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.CompileReq.getType())) { //编译
            CompileFormat compileFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), CompileFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).compileCode(compileFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.RunGroupReq.getType())) {//成组运行
            RunFormat runFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), RunFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).runGroup(runFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ContinueReq.getType())) {   //继续调试
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ChangeBPReq.getType())) {//增删断点
            ChangeBpOrWpFormat changeBpOrWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).changeBp(changeBpOrWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFollowVariateReq.getType())) {//继续展开变量信息
            String name = (String) socketMsg.getContent();
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).getFollowVariate(name);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SetWatchPointReq.getType())) {//设置观察点
            ChangeBpOrWpFormat changeBporWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).setWatchPoint(changeBporWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SaveCodeReq.getType())) {//保存学生答案
            SaveCodeFormat saveCodeFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), SaveCodeFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).saveStudentCode(saveCodeFormat.getEID(), saveCodeFormat.getStudentCode());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetErrorOrderReq.getType())) {//获取错误数据集
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).getErrorOrder(eId);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.HandleOrderReq.getType())) {//启用或禁用错误数据组
            HandleErrorOrderFormat handleErrorOrderFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), HandleErrorOrderFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).handleErrorOrder(handleErrorOrderFormat.getOrder(),
                    handleErrorOrderFormat.getAction(), handleErrorOrderFormat.getEID());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFirstPastCodeReq.getType())) {//获取第一次通过代码
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).getPastCode(eId, 0);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetLastPastCodeReq.getType())) {//获取上一次通过代码
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).getPastCode(eId, 1);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        }

        else if (socketMsg.getType().equals(SocketMsgEnum.GetBreakpointsReq.getType())) {//获取断点
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).getBreakpoints(eId);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        }
        else if (socketMsg.getType().equals(SocketMsgEnum.InterruptCompReq.getType())) {//终止编译
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).interruptCompile(eId);
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptRunReq.getType())) {//终止运行
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).interruptRun(eId);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ExeInputReq.getType())) {//程序输入
            ExeInputFormat exeInputFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ExeInputFormat.class);
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).exeInput(exeInputFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptInputReq.getType())) {//终止程序输入
            Integer eId = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = CODE_CONTROLLER_GROUP.get(DigestUtils.md5Hex(session.getId())).interruptInput(eId);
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
        log.info("session id:[{}]正在删除目录",sessionId);
        //文件夹形式存储一道题目的所有文件
        String path = "/var/my_anyview1/linux_any/" + sessionId;
        File filePath = new File(path);
        if (filePath.exists()) {
            FileDelete.removeDir(filePath);
            log.info("session id:[{}]删除目录完毕",session.getId());
        }
        Killer.KILLER_THREAD_POOL.submit(new Killer(sessionId));

        if (SESSION_ID_STUDENT_ID_MAP.containsKey(sessionId)) {
            log.info("在[SESSION_ID_STUDENT_ID_MAP]找到key为:[{}]的sessionId",sessionId);
            Integer studentId = SESSION_ID_STUDENT_ID_MAP.get(sessionId);
            STUDENT_ID_SESSION_MAP.remove(studentId);
            log.info("将[STUDENT_ID_SESSION_MAP]中studentId为[{}]的结点删除",studentId);
            studentService.updateLoginState((long) studentId);
            SESSION_ID_STUDENT_ID_MAP.remove(sessionId);
            log.info("将[SESSION_ID_STUDENT_ID_MAP]中sessionId为[{}]的结点删除",sessionId);
        } else {
            log.warn("在[SESSION_ID_STUDENT_ID_MAP]没有找到key为:[{}]的sessionId",sessionId);
        }
        CODE_CONTROLLER_GROUP.remove(sessionId);
        log.info("将[CODE_CONTROLLER_GROUP]中sessionId为[{}]的结点删除",sessionId);
        log.info("session id:[{}]删除相关数据完毕",sessionId);
    }

    private void destroySameStuChannel(Integer studentId) throws IOException {
        if (STUDENT_ID_SESSION_MAP.containsKey(studentId)) {
            log.info("在[STUDENT_ID_SESSION_MAP]找到key为:{}的studentId",studentId);
            Session session = STUDENT_ID_SESSION_MAP.remove(studentId);
            String sessionId = DigestUtils.md5Hex(session.getId());
            CODE_CONTROLLER_GROUP.remove(sessionId);
            SESSION_ID_STUDENT_ID_MAP.remove(sessionId);
            session.close();
            log.info("关闭session，session对应属性:id：{}; sid:{}",sessionId,studentId);
            log.info("清理studentId为{}的原数据完毕",studentId);
        } else {
            log.info("在[STUDENT_ID_SESSION_MAP]没有找到key为:{}的studentId，无需清理",studentId);
        }
        logContainer();
    }
    private void doNothing() {
        log.info("心跳检测");
    }


}
