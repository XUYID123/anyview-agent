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


@ServerEndpoint(value = "/websocket")
@Component
public class WebsocketEndpoint  {
    //静态变量，用来记录当前在线连接数,线程安全的。
    private static int onlineCount = 0;

    // concurrent包的线程安全Set，用来存放每个客户端对应的Session对象。
    private static CopyOnWriteArraySet<Session> clients = new CopyOnWriteArraySet<Session>();
    //存放所有客户端对应的codeController
    private static Map<String, CodeController> codeControllerGroup = new HashMap<>();

    public static Map<String, Integer> sessionId_sid_map = new HashMap<>();
    //<sid, session>map
    public static final Map<Integer, Session> sid_session_map = new ConcurrentHashMap<>();
    //与某个客户端在连接会话，需要通过它来给客户端发送数据
    private Session session;
    private String sessionId;

    private StudentService studentService = (StudentService) SpringUtil.getBean("studentServiceImpl");
    //创建路径
    private static SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
    public static String date = sdf.format(new Date());
    /**
     * 连接建立成功调用的方法*/
    @OnOpen
    public void onOpen(Session session)  {
        this.session = session;
        this.sessionId =  DigestUtils.md5Hex(session.getId());
        clients.add(session);
        addOnlineCount();
        System.out.println("sessionId:"+sessionId);
        //在线数加1
        System.out.println("有新连接加入！当前在线人数为" + getOnlineCount());
        String date1 = sdf.format(new Date());
        date = date1;
        codeControllerGroup.put(sessionId, new CodeController(sessionId));
    }

    /**
     * 连接关闭调用的方法
     */
    @OnClose
    public void onClose(Session session) {
        if(!sessionId_sid_map.containsKey(DigestUtils.md5Hex(session.getId()))) {
            //用md5使得sessionId能复杂化，免得被killer删除
            sessionId_sid_map.remove(DigestUtils.md5Hex(session.getId()));
            subOnlineCount();           //在线数减1
        }
        clients.remove(session);
        callback(session);
        System.out.println(DigestUtils.md5Hex(session.getId())+"号连接关闭！当前在线人数为" + getOnlineCount());
    }
    /**
     * 出现错误
     * @param session
     * @param error
     */
    @OnError
    public void onError(Session session, Throwable error) throws IOException {
        if(!sessionId_sid_map.containsKey(DigestUtils.md5Hex(session.getId()))) {
            sessionId_sid_map.remove(DigestUtils.md5Hex(session.getId()));
            subOnlineCount();           //在线数减1
        }
        clients.remove(session);
        session.close();
        error.printStackTrace();
    }
    /**
     * 实现服务器主动推送
     */
    public void sendMessage(String message,Session session) throws IOException {
        session.getAsyncRemote().sendText(message);
    }
    /**
     * 收到客户端消息后调用的方法
     *
     * @param message 客户端发送过来的消息*/
    @OnMessage
    public void onMessage(String message, Session session) throws
            Exception {
        System.out.println(message);
        SocketMsg socketMsg = JSON.parseObject(message, SocketMsg.class);
        System.out.println(socketMsg.getType());
        if (socketMsg.getType().equals(SocketMsgEnum.InitReq.getType())) {
            SocketMsg socketRes = new SocketMsg(SocketMsgEnum.InitRes.getType());
            Integer sid = JSON.toJavaObject((JSONObject) socketMsg.getContent(), InitFormat.class).getSID();
            String id = DigestUtils.md5Hex(session.getId());
            destroySameStuChannel(sid);  // 删除该sid已存在的channel
            this.sid_session_map.put(sid, session);  // 存入<sid, channel>映射
            this.sessionId_sid_map.put(id, sid);
            studentService.setLogin(sid);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);
        }
        else if (socketMsg.getType().equals(SocketMsgEnum.DebugReq.getType())) { //调试
            DebugFormat debugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), DebugFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).startDebug(debugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.StepReq.getType())) { //下一行，跳入自定义函数
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.NextReq.getType())) { //下一行
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.QuitDebugReq.getType())) { //终止调试
            QuitDebugFormat quitDebugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), QuitDebugFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).quitDebug(quitDebugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.CompileReq.getType())) { //编译
            CompileFormat compileFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), CompileFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).compileCode(compileFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.RunGroupReq.getType())) {//成组运行
            RunFormat runFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), RunFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).runGroup(runFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ContinueReq.getType())) {   //继续调试
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ChangeBPReq.getType())) {//增删断点
            ChangeBpOrWpFormat changeBpOrWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).changeBp(changeBpOrWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFollowVariateReq.getType())) {//继续展开变量信息
            String name = (String) socketMsg.getContent();
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getFollowVariate(name);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SetWatchPointReq.getType())) {//设置观察点
            ChangeBpOrWpFormat changeBporWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).setWatchPoint(changeBporWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SaveCodeReq.getType())) {//保存学生答案
            SaveCodeFormat saveCodeFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), SaveCodeFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).saveStudentCode(saveCodeFormat.getEID(), saveCodeFormat.getStudentCode());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetErrorOrderReq.getType())) {//获取错误数据集
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getErrorOrder(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.HandleOrderReq.getType())) {//启用或禁用错误数据组
            HandleErrorOrderFormat handleErrorOrderFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), HandleErrorOrderFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).handleErrorOrder(handleErrorOrderFormat.getOrder(),
                    handleErrorOrderFormat.getAction(), handleErrorOrderFormat.getEID());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFirstPastCodeReq.getType())) {//获取第一次通过代码
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getPastCode(eID, 0);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetLastPastCodeReq.getType())) {//获取上一次通过代码
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getPastCode(eID, 1);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        }

        else if (socketMsg.getType().equals(SocketMsgEnum.GetBreakpointsReq.getType())) {//获取断点
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).getBreakpoints(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        }
        else if (socketMsg.getType().equals(SocketMsgEnum.InterruptCompReq.getType())) {//终止编译
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).interruptCompile(eID);
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptRunReq.getType())) {//终止运行
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).interruptRun(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ExeInputReq.getType())) {//程序输入
            ExeInputFormat exeInputFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ExeInputFormat.class);
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).exeInput(exeInputFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptInputReq.getType())) {//终止程序输入
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = this.codeControllerGroup.get(DigestUtils.md5Hex(session.getId())).interruptInput(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.HeartBeatReq.getType())) {//心跳包请求
            doNothing();
        }
    }

    public static synchronized int getOnlineCount() {
        return onlineCount;
    }

    public static synchronized void addOnlineCount() {
        WebsocketEndpoint.onlineCount++;
    }

    public static synchronized void subOnlineCount() {
        WebsocketEndpoint.onlineCount--;
    }

    private void callback(Session session) {
        //删除目录
        String id = DigestUtils.md5Hex(session.getId());
        System.out.println(id + "断开链接");
        String path = "/var/my_anyview1/linux_any/" + id; //文件夹形式存储一道题目的所有文件
        File filePath = new File(path);
        if (filePath.exists()) {
            FileDelete.removeDir(filePath);
        }
        Thread killer = new Killer(id);
        killer.setDaemon(true);
        killer.start();

        if (this.sessionId_sid_map.containsKey(id)) {
            Integer sid = this.sessionId_sid_map.get(id);
            this.sid_session_map.remove(sid);
            //AnyviewApplication_gdb.codeControllerGroup.get(id).updateExerciseStatus(AnyviewApplication_gdb.ctx_id_map.get(id));
            studentService.updateLoginState((long) sid);
            this.sessionId_sid_map.remove(id);
        }
        this.codeControllerGroup.remove(id);
    }

    private void destroySameStuChannel(Integer sid) throws IOException {
        if (this.sid_session_map.containsKey(sid)) {
            Session session = this.sid_session_map.get(sid);
            String id = DigestUtils.md5Hex(session.getId());
            this.sessionId_sid_map.remove(id);
            this.sid_session_map.remove(sid);
            session.close();
            System.out.println("关闭SessionId：" + id + "; sid: " + sid);
        }

    }
    private void doNothing() {
    }


}
