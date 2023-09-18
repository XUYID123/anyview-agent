package com.anyview.hashring;

import com.anyview.constants.MessageTypeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Date;

/**
 * @author Makonike
 * @date 2022-10-05 21:11
 **/
public class ConsistentHashingMessage implements Serializable {

    private static final Logger logger = LoggerFactory.getLogger(ConsistentHashingMessage.class);
    private static final long serialVersionUID = -6637831845278182827L;

    /** 消息类型 **/
    private Integer type;

    /** 消息内容 **/
    private String content;


    /** 客户端所连接的服务端的局域网 IP，或唯一标识 **/
    private String serverIp;

    /** 时间戳 **/
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date timestamp;

    public static ConsistentHashingMessage toUserOrServerMessage(final MessageTypeEnum type, final String content) {
        ConsistentHashingMessage webSocketMessage = new ConsistentHashingMessage()
                .setType(type.code()).setContent(content)
                .setTimestamp(new Date());
        try {
            webSocketMessage = webSocketMessage.setServerIp(InetAddress.getLocalHost().getHostAddress());
        } catch (UnknownHostException e) {
            String unknownIp = "0.0.0.0";
            logger.error("获取实例 IP 失败，将被赋值为 {}: {}", unknownIp, e.getMessage());
            webSocketMessage.setServerIp(unknownIp);
        }
        return webSocketMessage;
    }

    public Integer getType() {
        return type;
    }

    public ConsistentHashingMessage setType(Integer type) {
        this.type = type;
        return this;
    }

    public String getContent() {
        return content;
    }

    public ConsistentHashingMessage setContent(String content) {
        this.content = content;
        return this;
    }

    public String getServerIp() {
        return serverIp;
    }

    public ConsistentHashingMessage setServerIp(String serverIp) {
        this.serverIp = serverIp;
        return this;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public ConsistentHashingMessage setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
        return this;
    }

    @Override
    public String toString() {
        return "WebSocketMessage{" +
                "type=" + type +
                ", content='" + content + '\'' +
                ", serverIp='" + serverIp + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }

}
