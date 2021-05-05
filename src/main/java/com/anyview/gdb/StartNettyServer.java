package com.anyview.gdb;

import com.anyview.gdb.netty.WebSocketServer;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;

/**
 * @author jingshanccc
 * @description: netty启动类
 * @create: 2019-03-24 20:20
 */
@Component
public class StartNettyServer implements ApplicationListener<ContextRefreshedEvent> {
    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        //启动netty服务器
        System.out.println("启动netty服务器");
        if (event.getApplicationContext().getParent()==null){
            try {
                WebSocketServer.getInstance().start();
            }catch (Exception e){
                e.printStackTrace();
            }
        }
    }
}
