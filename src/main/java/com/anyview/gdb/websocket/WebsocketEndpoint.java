package com.anyview.gdb.websocket;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.anyview.gdb.controller.CodeController;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.enums.SocketMsgEnum;

import com.anyview.gdb.service.StudentService;
import com.anyview.gdb.utils.FileDelete;
import com.anyview.gdb.utils.Killer;
import com.anyview.gdb.utils.SpringUtil;

import org.apache.commons.codec.digest.DigestUtils;
import org.apache.poi.ss.formula.functions.T;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebAppRootListener;

import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.websocket.*;
import javax.websocket.server.ServerEndpoint;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.atomic.AtomicInteger;


@ServerEndpoint(value = "/websocket")
@Component
public class WebsocketEndpoint  {
    //静态变量，用来记录当前在线连接数,线程安全的。
    private static final AtomicInteger onlineCount = new AtomicInteger(0);

    // concurrent包的线程安全Set，用来存放每个客户端对应的Session对象。
    private static final CopyOnWriteArraySet<Session> clients = new CopyOnWriteArraySet<>();
    //存放所有客户端对应的codeController
    private static final Map<String, CodeController> codeControllerGroup = new ConcurrentHashMap<>();

    public static final Map<String, Integer> sessionId_sid_map = new ConcurrentHashMap<>();
    //<sid, session>map
    public static final Map<Integer, Session> sid_session_map = new ConcurrentHashMap<>();


    private StudentService studentService = (StudentService) SpringUtil.getBean("studentServiceImpl");

    private static Logger log = LoggerFactory.getLogger(WebsocketEndpoint.class);
    /**
     * 连接建立成功调用的方法*/
    @OnOpen
    public void onOpen(Session session)  {
        String sessionId =  DigestUtils.md5Hex(session.getId());
        clients.add(session);
        //在线数加1
        Integer count=onlineCount.incrementAndGet();
        log.info("有新连接加入！sessionId为{}",sessionId);
        log.info("有新连接加入！当前在线人数为{}",count);
        codeControllerGroup.put(sessionId, new CodeController(sessionId));
    }

    /**
     * 连接关闭调用的方法
     */
    @OnClose
    public void onClose(Session session) {
        String sessionId = DigestUtils.md5Hex(session.getId());
        if(sessionId_sid_map.containsKey(sessionId)) {
            sessionId_sid_map.remove(DigestUtils.md5Hex(session.getId()));
            log.error("sessionId为{}的连接关闭！当前在线人数为{}",sessionId,onlineCount.decrementAndGet());        //在线数减1
        }
        clients.remove(session);
        callback(session);
    }
    /**
     * 出现错误
     * @param session
     * @param error
     */
    @OnError
    public void onError(Session session, Throwable error) throws IOException {
        String sessionId=DigestUtils.md5Hex(session.getId());
        if(sessionId_sid_map.containsKey(sessionId)) {
            sessionId_sid_map.remove(sessionId);
                       //在线数减1
            log.error("sessionId为{}的连接出现错误！当前在线人数为{}",sessionId,onlineCount.decrementAndGet());
        }
        clients.remove(session);
        session.close();
        error.printStackTrace();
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
        SocketMsg socketMsg = JSON.parseObject(message, SocketMsg.class);
        log.info("收到客服端sessionId为{}发来消息{}，消息类型为{}",
                DigestUtils.md5Hex(session.getId()),message,socketMsg.getType());
        SocketMsg socketRes=null;
        if (socketMsg.getType().equals(SocketMsgEnum.InitReq.getType())) {
            socketRes = new SocketMsg(SocketMsgEnum.InitRes.getType());
            Integer sid = JSON.toJavaObject((JSONObject) socketMsg.getContent(), InitFormat.class).getSID();
            String id = DigestUtils.md5Hex(session.getId());
            destroySameStuChannel(sid);  // 删除该sid已存在的channel
            sid_session_map.put(sid, session);  // 存入<sid, channel>映射
            sessionId_sid_map.put(id, sid);
            studentService.setLogin(sid);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);
        }
        else if (socketMsg.getType().equals(SocketMsgEnum.DebugReq.getType())) { //调试
            DebugFormat debugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), DebugFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).startDebug(debugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.StepReq.getType())) { //下一行，跳入自定义函数
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.NextReq.getType())) { //下一行
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.QuitDebugReq.getType())) { //终止调试
            QuitDebugFormat quitDebugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), QuitDebugFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).quitDebug(quitDebugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.CompileReq.getType())) { //编译
            CompileFormat compileFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), CompileFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).compileCode(compileFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.RunGroupReq.getType())) {//成组运行
            RunFormat runFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), RunFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).runGroup(runFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ContinueReq.getType())) {   //继续调试
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ChangeBPReq.getType())) {//增删断点
            ChangeBpOrWpFormat changeBpOrWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).changeBp(changeBpOrWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFollowVariateReq.getType())) {//继续展开变量信息
            String name = (String) socketMsg.getContent();
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getFollowVariate(name);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SetWatchPointReq.getType())) {//设置观察点
            ChangeBpOrWpFormat changeBporWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).setWatchPoint(changeBporWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SaveCodeReq.getType())) {//保存学生答案
            SaveCodeFormat saveCodeFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), SaveCodeFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).saveStudentCode(saveCodeFormat.getEID(), saveCodeFormat.getStudentCode());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetErrorOrderReq.getType())) {//获取错误数据集
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getErrorOrder(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.HandleOrderReq.getType())) {//启用或禁用错误数据组
            HandleErrorOrderFormat handleErrorOrderFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), HandleErrorOrderFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).handleErrorOrder(handleErrorOrderFormat.getOrder(),
                    handleErrorOrderFormat.getAction(), handleErrorOrderFormat.getEID());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFirstPastCodeReq.getType())) {//获取第一次通过代码
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getPastCode(eID, 0);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetLastPastCodeReq.getType())) {//获取上一次通过代码
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getPastCode(eID, 1);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        }

        else if (socketMsg.getType().equals(SocketMsgEnum.GetBreakpointsReq.getType())) {//获取断点
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getBreakpoints(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        }
        else if (socketMsg.getType().equals(SocketMsgEnum.InterruptCompReq.getType())) {//终止编译
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).interruptCompile(eID);
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptRunReq.getType())) {//终止运行
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).interruptRun(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ExeInputReq.getType())) {//程序输入
            ExeInputFormat exeInputFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ExeInputFormat.class);
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).exeInput(exeInputFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptInputReq.getType())) {//终止程序输入
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            socketRes = codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).interruptInput(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.HeartBeatReq.getType())) {//心跳包请求
            doNothing();
        }
    }

    private void callback(Session session) {
        //删除目录
        String id = DigestUtils.md5Hex(session.getId());
        log.info("{}断开连接",id);
        String path = "/var/my_anyview1/linux_any/" + id; //文件夹形式存储一道题目的所有文件
        File filePath = new File(path);
        if (filePath.exists()) {
            FileDelete.removeDir(filePath);
        }
        Thread killer = new Killer(id);
        killer.setDaemon(true);
        killer.start();

        if (sessionId_sid_map.containsKey(id)) {
            Integer sid = sessionId_sid_map.get(id);
            sid_session_map.remove(sid);
            //AnyviewApplication_gdb.codeControllerGroup.get(id).updateExerciseStatus(AnyviewApplication_gdb.ctx_id_map.get(id));
            studentService.updateLoginState((long) sid);
            sessionId_sid_map.remove(id);
        }
        codeControllerGroup.remove(id);
    }

    private void destroySameStuChannel(Integer sid) throws IOException {
        if (sid_session_map.containsKey(sid)) {
            Session session = sid_session_map.get(sid);
            String id = DigestUtils.md5Hex(session.getId());
            sessionId_sid_map.remove(id);
            sid_session_map.remove(sid);
            session.close();
            log.info("关闭SessionId：{}; sid:{}",id,sid);
        }

    }
    private void doNothing() {
    }


}
