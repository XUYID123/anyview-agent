package com.anyview.gdb.netty;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.anyview.gdb.GdbApplication;
import com.anyview.gdb.controller.CodeController;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.enums.SocketMsgEnum;
import com.anyview.gdb.service.StudentService;
import com.anyview.gdb.utils.FileDelete;
import com.anyview.gdb.utils.Killer;
import com.anyview.gdb.utils.SpringUtil;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * @author jingshanccc
 * @description: textWebSocketFrame是专门用来传输webSocket文本类的消息的frame载体
 * @create: 2019-03-24 15:17
 */
public class WSServerHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {



    private StudentService studentService = (StudentService) SpringUtil.getBean("studentServiceImpl");
    //创建路径
    private static SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
    public static String date = sdf.format(new Date());

    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame msg) throws Exception {
        Channel curChannel = ctx.channel();
        //InetSocketAddress remoteAddress = (InetSocketAddress) curChannel.remoteAddress();
        //String ip = remoteAddress.getAddress().getHostAddress();
        //int port = remoteAddress.getPort();

        SocketMsg socketMsg = JSON.parseObject(msg.text(), SocketMsg.class);

        System.out.println(socketMsg.getType());
        if (socketMsg.getType().equals(SocketMsgEnum.InitReq.getType())) {
            SocketMsg socketRes = new SocketMsg(SocketMsgEnum.InitRes.getType());
            Integer sid = JSON.toJavaObject((JSONObject) socketMsg.getContent(), InitFormat.class).getSID();
            String id = ctx.channel().id().asShortText();
            destroySameStuChannel(sid);  // 删除该sid已存在的channel
            GdbApplication.sid_channel_map.put(sid, ctx.channel());  // 存入<sid, channel>映射
            GdbApplication.ctx_id_map.put(id, sid);

            System.out.println(GdbApplication.ctx_id_map);
            System.out.println(GdbApplication.sid_channel_map);

            studentService.setLogin(sid);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        }/* else if (socketMsg.getType().equals(SocketMsgEnum.QuestionReq.getType())) { //获取题目
            int eid = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = AnyviewApplication_gdb.codeControllerGroup.get(ctx.channel().id().asShortText()).getQuestion(eid);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.CloseQuestionReq.getType())) { //获取题目
            int eid = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = AnyviewApplication_gdb.codeControllerGroup.get(ctx.channel().id().asShortText()).closeQuestion(eid);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        }*/ else if (socketMsg.getType().equals(SocketMsgEnum.DebugReq.getType())) { //调试
            DebugFormat debugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), DebugFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).startDebug(debugFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.StepReq.getType())) { //下一行，跳入自定义函数
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).nextStep(nextStepFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.NextReq.getType())) { //下一行
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).nextStep(nextStepFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.QuitDebugReq.getType())) { //终止调试
            QuitDebugFormat quitDebugFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), QuitDebugFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).quitDebug(quitDebugFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.CompileReq.getType())) { //编译
            CompileFormat compileFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), CompileFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).compileCode(compileFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.RunGroupReq.getType())) {//成组运行
            RunFormat runFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), RunFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).runGroup(runFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.ContinueReq.getType())) {   //继续调试
            NextStepFormat nextStepFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), NextStepFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).nextStep(nextStepFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.ChangeBPReq.getType())) {//增删断点
            ChangeBpOrWpFormat changeBpOrWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).changeBp(changeBpOrWpFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFollowVariateReq.getType())) {//继续展开变量信息
            String name = (String) socketMsg.getContent();
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).getFollowVariate(name);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.SetWatchPointReq.getType())) {//设置观察点
            ChangeBpOrWpFormat changeBporWpFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ChangeBpOrWpFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).setWatchPoint(changeBporWpFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.SaveCodeReq.getType())) {//保存学生答案
            SaveCodeFormat saveCodeFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), SaveCodeFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).saveStudentCode(saveCodeFormat.getEID(), saveCodeFormat.getStudentCode());
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetErrorOrderReq.getType())) {//获取错误数据集
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).getErrorOrder(eID);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.HandleOrderReq.getType())) {//启用或禁用错误数据组
            HandleErrorOrderFormat handleErrorOrderFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), HandleErrorOrderFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).handleErrorOrder(handleErrorOrderFormat.getOrder(),
                    handleErrorOrderFormat.getAction(), handleErrorOrderFormat.getEID());
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetFirstPastCodeReq.getType())) {//获取第一次通过代码
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).getPastCode(eID, 0);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.GetLastPastCodeReq.getType())) {//获取上一次通过代码
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).getPastCode(eID, 1);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        }
        /*else if (socketMsg.getType().equals(SocketMsgEnum.SaveBreakpointsReq.getType())) {//保存断点
            SaveBPFormat saveBPFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), SaveBPFormat.class);
            SocketMsg socketRes = AnyviewApplication_gdb.codeControllerGroup.get(ctx.channel().id().asShortText()).saveBreakpoints(saveBPFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        }else if (socketMsg.getType().equals(SocketMsgEnum.SaveWatchpointsReq.getType())) {//保存观察点
            SaveWPFormat saveWPFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), SaveWPFormat.class);
            SocketMsg socketRes = AnyviewApplication_gdb.codeControllerGroup.get(ctx.channel().id().asShortText()).saveWatchpoints(saveWPFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } */
        else if (socketMsg.getType().equals(SocketMsgEnum.GetBreakpointsReq.getType())) {//获取断点
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).getBreakpoints(eID);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } /*else if (socketMsg.getType().equals(SocketMsgEnum.GetWatchpointsReq.getType())) {//获取观察点
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = AnyviewApplication_gdb.codeControllerGroup.get(ctx.channel().id().asShortText()).getWatchpoints(eID);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        }*/ else if (socketMsg.getType().equals(SocketMsgEnum.InterruptCompReq.getType())) {//终止编译
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).interruptCompile(eID);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptRunReq.getType())) {//终止运行
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).interruptRun(eID);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.ExeInputReq.getType())) {//程序输入
            ExeInputFormat exeInputFormat = JSON.toJavaObject((JSONObject) socketMsg.getContent(), ExeInputFormat.class);
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).exeInput(exeInputFormat);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.InterruptInputReq.getType())) {//终止程序输入
            Integer eID = JSON.toJavaObject((JSONObject) socketMsg.getContent(), EID.class).getEID();
            SocketMsg socketRes = GdbApplication.codeControllerGroup.get(ctx.channel().id().asShortText()).interruptInput(eID);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));

        } else if (socketMsg.getType().equals(SocketMsgEnum.HeartBeatReq.getType())) {//心跳包请求
            //SocketMsg socketRes = new SocketMsg(SocketMsgEnum.HeartBeatRes.getType());
            //ctx.channel().writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(socketRes)));
            doNothing();
        }

    }

    @Override
    public void handlerAdded(ChannelHandlerContext ctx) {
        // 销毁重复登录带来的冗余channel

        // 添加
        GdbApplication.clients.add(ctx.channel());
        System.out.println("客户端的channelId为：" + ctx.channel().id().asShortText());
        String date1 = sdf.format(new Date());
        date = date1;
        GdbApplication.codeControllerGroup.put(ctx.channel().id().asShortText(), new CodeController(ctx.channel().id().asShortText()));
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) {
        Channel curChannel = ctx.channel();
        //默认会执行remove操作 即从AnyviewApplication_gdb.clients移除当前客户端的channel
        GdbApplication.clients.remove(curChannel);
        //将已登录用户移除
        ChannelIdRel.removeByValue(curChannel);

        callback(ctx);
    }

    private void callback(ChannelHandlerContext ctx) {
        //删除目录
        String id = ctx.channel().id().asShortText();
        System.out.println(id + "断开链接");
        String path = "/var/my_anyview1/linux_any/" + id; //文件夹形式存储一道题目的所有文件
        File filePath = new File(path);
        if (filePath.exists()) {
            FileDelete.removeDir(filePath);
        }
        Thread killer = new Killer(id);
        killer.setDaemon(true);
        killer.start();

        if (GdbApplication.ctx_id_map.containsKey(id)) {
            Integer sid = GdbApplication.ctx_id_map.get(id);
            GdbApplication.sid_channel_map.remove(sid);
            //AnyviewApplication_gdb.codeControllerGroup.get(id).updateExerciseStatus(AnyviewApplication_gdb.ctx_id_map.get(id));
            studentService.updateLoginState((long) sid);
            GdbApplication.ctx_id_map.remove(id);
        }
        GdbApplication.codeControllerGroup.remove(id);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        handlerRemoved(ctx);
        Channel channel = ctx.channel();
        cause.printStackTrace();
        channel.close();
        GdbApplication.clients.remove(channel);
        ChannelIdRel.removeByValue(channel);
        callback(ctx);
    }

    private void doNothing() {
    }

    private void destroySameStuChannel(Integer sid) {
        if (GdbApplication.sid_channel_map.containsKey(sid)) {
            Channel channel = GdbApplication.sid_channel_map.get(sid);
            String id = channel.id().asShortText();
            GdbApplication.ctx_id_map.remove(id);
            GdbApplication.sid_channel_map.remove(sid);
            channel.close();
            System.out.println("关闭channelId：" + id + "; sid: " + sid);
        }

    }
}
