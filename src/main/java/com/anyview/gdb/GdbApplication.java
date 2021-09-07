package com.anyview.gdb;

import com.anyview.gdb.controller.CodeController;
import com.anyview.gdb.netty.WebSocketServer;
import io.netty.channel.Channel;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.concurrent.GlobalEventExecutor;
import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@SpringBootApplication
@Configuration
@MapperScan("com.anyview.dao")
@EnableCaching
public class GdbApplication {

//
//    /** 存放所有连接到服务的的客户端channel*/
//    public static ChannelGroup clients = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);
//    /** 存放所有客户端对应的codeController*/
//    public static Map<String, CodeController> codeControllerGroup = new ConcurrentHashMap<>();
//    public static Map<String, Integer> ctx_id_map = new ConcurrentHashMap<>();
//
//    public static final Map<Integer, Channel> sid_channel_map = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        SpringApplication.run(GdbApplication.class, args);
//        try {
////            new WebSocketServer().start();
////            log.info("显式启动WebSocketServer");
//
//        }catch (Exception e){
//            log.info("NettyServerError:"+e.getMessage());
//        }
    }


}

