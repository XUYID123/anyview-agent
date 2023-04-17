package com.anyview.websocket.controller;

import com.anyview.dto.SocketMsg;
import com.anyview.dto.UserInfo;
import com.anyview.utils.JwtUtil;
import com.anyview.websocket.server.WebSocketServer;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author linjz
 */
@RestController
@RequestMapping("/websocket")
public class WebsocketController {

    /**
     * websocket模块对外提供的发送消息接口
     */
    @RequestMapping("/send")
    public  <T> void sendMessage(SocketMsg<?> socketMsg){
        String token = socketMsg.getToken();
        UserInfo user = JwtUtil.getCurrentUser(token);
        WebSocketServer.sendObjectMessage(socketMsg,user.getRoleId(),user.getId());
    }


    /**
     * 获取对应角色的连接数量
     * @param roleId 角色id
     * @return
     */
    @RequestMapping("/countuser")
    public Integer countUser(Long roleId){
        return WebSocketServer.countUser(roleId);
    }

    /**
     * 获取所有角色连接数
     * @return 所有连接数
     */
    @RequestMapping("/count")
    public Integer count() {
        return WebSocketServer.count();
    }

}
