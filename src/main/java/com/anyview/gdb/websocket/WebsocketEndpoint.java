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

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import javax.websocket.*;
import javax.websocket.server.ServerEndpoint;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;


@ServerEndpoint(value = "/websocket")
@Component
@Slf4j
public class WebsocketEndpoint  {
    //静态变量，用来记录当前在线连接数,线程安全的。
    private static final AtomicInteger ONLINE_COUNT = new AtomicInteger(0);
    //存放所有客户端对应的codeController
    private static final Map<String, CodeController> CODE_CONTROLLER_MAP = new ConcurrentHashMap<>();

    public static final Map<String, Integer> SESSION_ID_SID_MAP = new ConcurrentHashMap<>();
    //<sid, session>map
    public static final Map<Integer, Session> SID_SESSION_MAP = new ConcurrentHashMap<>();

    private final StudentService studentService = (StudentService) SpringUtil.getBean("studentServiceImpl");

    private static final ExecutorService THREAD_POOL = new ThreadPoolExecutor(10, Integer.MAX_VALUE, 120,
            TimeUnit.SECONDS, new LinkedBlockingQueue<>());

    @PreDestroy
    public void exit() {
        THREAD_POOL.shutdown();
    }
    /**
     * 连接建立成功调用的方法*/
    @OnOpen
    public void onOpen(Session session)  {
        //与某个客户端在连接会话，需要通过它来给客户端发送数据
        String sessionId =  DigestUtils.md5Hex(session.getId());
        addOnlineCount();
        log.info("sessionId:"+sessionId);
        //在线数加1
        log.info("有新连接加入！当前在线人数为" + getOnlineCount());

        CODE_CONTROLLER_MAP.put(sessionId, new CodeController(sessionId));
    }

    /**
     * 连接关闭调用的方法
     */
    @OnClose
    public void onClose(Session session) {
        if(!SESSION_ID_SID_MAP.containsKey(DigestUtils.md5Hex(session.getId()))) {
            //用md5使得sessionId能复杂化，免得被killer删除
            SESSION_ID_SID_MAP.remove(DigestUtils.md5Hex(session.getId()));
            subOnlineCount();           //在线数减1
        }
        callback(session);
        log.info(DigestUtils.md5Hex(session.getId())+"号连接关闭！当前在线人数为" + getOnlineCount());
    }
    /**
     * 出现错误
     * @param session
     * @param error
     */
    @OnError
    public void onError(Session session, Throwable error) throws IOException {
        if(!SESSION_ID_SID_MAP.containsKey(DigestUtils.md5Hex(session.getId()))) {
            SESSION_ID_SID_MAP.remove(DigestUtils.md5Hex(session.getId()));
            subOnlineCount();           //在线数减1
        }
        session.close();
        log.error("{}",error.getMessage());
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
        log.info(message);
        SocketMsg socketMsg = JSON.parseObject(message, SocketMsg.class);
        System.out.println(socketMsg.getType());
        if (socketMsg.getType().equals(SocketMsgEnum.InitReq.getType())) {
            SocketMsg socketRes = new SocketMsg(SocketMsgEnum.InitRes.getType());
            Integer sid = JSON.toJavaObject((JSONObject) socketMsg.getContent(), InitFormat.class).getSID();
            String id = DigestUtils.md5Hex(session.getId());
            destroySameStuChannel(sid);  // 删除该sid已存在的channel
            SID_SESSION_MAP.put(sid, session);  // 存入<sid, channel>映射
            SESSION_ID_SID_MAP.put(id, sid);
            studentService.setLogin(sid);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);
        }
        else if (socketMsg.getType().equals(SocketMsgEnum.DebugReq.getType())) { //调试
            DebugFormat debugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), DebugFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).startDebug(debugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.StepReq.getType())) { //下一行，跳入自定义函数
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.NextReq.getType())) { //下一行
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.QuitDebugReq.getType())) { //终止调试
            QuitDebugFormat quitDebugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), QuitDebugFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).quitDebug(quitDebugFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.CompileReq.getType())) { //编译
            CompileFormat compileFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), CompileFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).compileCode(compileFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.RunGroupReq.getType())) {//成组运行
            RunFormat runFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), RunFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).runGroup(runFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ContinueReq.getType())) {   //继续调试
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).nextStep(nextStepFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ChangeBPReq.getType())) {//增删断点
            ChangeBpOrWpFormat changeBpOrWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).changeBp(changeBpOrWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFollowVariateReq.getType())) {//继续展开变量信息
            String name = (String) socketMsg.getContent();
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).getFollowVariate(name);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SetWatchPointReq.getType())) {//设置观察点
            ChangeBpOrWpFormat changeBporWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).setWatchPoint(changeBporWpFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.SaveCodeReq.getType())) {//保存学生答案
            SaveCodeFormat saveCodeFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), SaveCodeFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).saveStudentCode(saveCodeFormat.getEID(), saveCodeFormat.getStudentCode());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetErrorOrderReq.getType())) {//获取错误数据集
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).getErrorOrder(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.HandleOrderReq.getType())) {//启用或禁用错误数据组
            HandleErrorOrderFormat handleErrorOrderFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), HandleErrorOrderFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).handleErrorOrder(handleErrorOrderFormat.getOrder(),
                    handleErrorOrderFormat.getAction(), handleErrorOrderFormat.getEID());
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFirstPastCodeReq.getType())) {//获取第一次通过代码
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).getPastCode(eID, 0);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetLastPastCodeReq.getType())) {//获取上一次通过代码
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).getPastCode(eID, 1);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        }

        else if (socketMsg.getType().equals(SocketMsgEnum.GetBreakpointsReq.getType())) {//获取断点
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).getBreakpoints(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        }
        else if (socketMsg.getType().equals(SocketMsgEnum.InterruptCompReq.getType())) {//终止编译
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).interruptCompile(eID);
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptRunReq.getType())) {//终止运行
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).interruptRun(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.ExeInputReq.getType())) {//程序输入
            ExeInputFormat exeInputFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ExeInputFormat.class);
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).exeInput(exeInputFormat);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptInputReq.getType())) {//终止程序输入
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = CODE_CONTROLLER_MAP.get(DigestUtils.md5Hex(session.getId())).interruptInput(eID);
            socketRes.setTimestamp(socketMsg.getTimestamp());
            sendMessage(JSON.toJSONString(socketRes),session);

        } else if (socketMsg.getType().equals(SocketMsgEnum.HeartBeatReq.getType())) {//心跳包请求
            doNothing();
        }
    }

    public static int getOnlineCount() {
        return ONLINE_COUNT.get();
    }

    public static synchronized void addOnlineCount() {
        ONLINE_COUNT.getAndAdd(1);
    }

    public static void subOnlineCount() {
        ONLINE_COUNT.getAndAdd(-1);
    }

    private void callback(Session session) {
        //删除目录
        String id = DigestUtils.md5Hex(session.getId());
        log.info(id + "断开链接");
        String path = "/var/my_anyview1/linux_any/" + id; //文件夹形式存储一道题目的所有文件
        File filePath = new File(path);
        if (filePath.exists()) {
            FileDelete.removeDir(filePath);
        }

        THREAD_POOL.submit(new Killer(id));
        if (SESSION_ID_SID_MAP.containsKey(id)) {
            Integer sid = SESSION_ID_SID_MAP.get(id);
            SID_SESSION_MAP.remove(sid);
            //AnyviewApplication_gdb.codeControllerGroup.get(id).updateExerciseStatus(AnyviewApplication_gdb.ctx_id_map.get(id));
            studentService.updateLoginState((long) sid);
            SESSION_ID_SID_MAP.remove(id);
        }
        CODE_CONTROLLER_MAP.remove(id);
    }

    private void destroySameStuChannel(Integer sid) throws IOException {
        if (SID_SESSION_MAP.containsKey(sid)) {
            Session session = SID_SESSION_MAP.get(sid);
            String id = DigestUtils.md5Hex(session.getId());
            SESSION_ID_SID_MAP.remove(id);
            SID_SESSION_MAP.remove(sid);
            session.close();
            log.info("关闭SessionId：" + id + "; sid: " + sid);
        }

    }
    private void doNothing() {
    }


}
