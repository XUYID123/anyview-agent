package com.anyview.gdb;

import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;
import com.anyview.gdb.controller.CodeController;
import com.anyview.gdb.dto.DebugFormat;
import com.anyview.gdb.dto.QuitDebugFormat;
import com.anyview.gdb.dto.RunFormat;
import com.anyview.gdb.netty.WebSocketServer;
import io.netty.channel.Channel;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.concurrent.GlobalEventExecutor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.util.WebAppRootListener;

import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@SpringBootApplication
@Configuration
//扫描mapper接口
@MapperScan("com.anyview.dao")
@EnableCaching
public class GdbApplication {


    //存放所有连接到服务的的客户端channel
    public static ChannelGroup clients = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);
    //存放所有客户端对应的codeController
    public static Map<String, CodeController> codeControllerGroup = new HashMap<>();
    public static Map<String, Integer> ctx_id_map = new HashMap<>();

    //<sid, channel>map
    public static final Map<Integer, Channel> sid_channel_map = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        SpringApplication.run(GdbApplication.class, args);
        try {
            new WebSocketServer().start();
            System.out.println("显式启动WebSocketServer");
//            CodeController codeController = new CodeController("1");
//            VisualType visualType = codeController.textVisualType();
//            VisualRelationship visualRelationship = codeController.textVisualRelationship();
//            Question question = codeController.textQuestion();
//            Exercise exercise = codeController.textExercise();
//            codeController.update(exercise);
//            RunFormat runFormat = new RunFormat();
//            runFormat.setEID(11635);
//            runFormat.setIsTeacher(false);
//            runFormat.setQuestionFullName("DC02PE90");
//            DebugFormat debugFormat = new DebugFormat();
//            debugFormat.setBp("15");
//            debugFormat.setEID(11635);
//            debugFormat.setIsTeacher(false);
//            debugFormat.setQuestionFullName("DC02PE90");
//            RunFormat runFormat = new RunFormat();
//            runFormat.setEID(11635);
//            runFormat.setIsTeacher(false);
//            runFormat.setQuestionFullName("DC02PE90");
//            codeController.startDebug(debugFormat);
//            QuitDebugFormat quitDebugFormat = new QuitDebugFormat();
//            quitDebugFormat.setEID(11635);
//            quitDebugFormat.setIsTeacher(false);
           // codeController.quitDebug(quitDebugFormat);
        }catch (Exception e){
            System.out.println("NettyServerError:"+e.getMessage());
        }
    }


}

