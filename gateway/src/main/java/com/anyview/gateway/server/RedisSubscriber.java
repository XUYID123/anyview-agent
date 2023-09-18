package com.anyview.gateway.server;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.HashRingConstant;
import com.anyview.gateway.config.HashLoadBalanceProperties;
import com.anyview.hashring.ConsistentHashRouter;
import com.anyview.hashring.VirtualNode;
import com.anyview.hashring.ConsistentHashingMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Redis Pub/Sub
 * 用于解决websocket服务实例上下线通知
 * 当一个websocket服务实例启动但还未注册到nacos时，可能已经有部分的客户端连接上了之前的websocket服务实例
 * 当该websocket服务实例注册到服务后，会启动负载均衡，通知之前部分客户端连接断开，导向重连至本服务实例
 * @author Makonike
 * @date 2022-10-05 21:03
 **/
@Component
public class RedisSubscriber {

    private static final Logger logger = LoggerFactory.getLogger(RedisSubscriber.class);

    final DiscoveryClient discoveryClient;
    final HashLoadBalanceProperties webSocketProperties;
    final RedisTemplate<String, Object> redisTemplate;
    final FanoutSender fanoutSender;
    private ConsistentHashRouter<ServiceNode> consistentHashRouter;
    private static ObjectMapper objectMapper = new ObjectMapper();


    public RedisSubscriber(DiscoveryClient discoveryClient,
                           HashLoadBalanceProperties webSocketProperties,
                           ConsistentHashRouter<ServiceNode> consistentHashRouter,
                           RedisTemplate<String, Object> redisTemplate,
                           FanoutSender fanoutSender) {
        this.discoveryClient = discoveryClient;
        this.webSocketProperties = webSocketProperties;
        this.consistentHashRouter = consistentHashRouter;
        this.redisTemplate = redisTemplate;
        this.fanoutSender = fanoutSender;
    }

    public void setConsistentHashRouter(ConsistentHashRouter<ServiceNode> consistentHashRouter) {
        this.consistentHashRouter = consistentHashRouter;
    }


    /**
     * Redis 订阅者消费, 默认方法名为 handleMessage,
     *
     * @param webSocketMessageJson WebSocket 实例上下线事件的消息： WebSocketMessage 对象的序列化字符串
     * @see <a href="https://lawrenceli.me/blog/websocket-cluster">WebSocket 集群方案</a>
     * @see com.anyview.gateway.config.RedisConfig
     */
    @SuppressWarnings("unused")
    public void handleMessage(String webSocketMessageJson) throws InterruptedException {
        ConsistentHashingMessage consistentHashingMessage = JSON.parseObject(webSocketMessageJson, ConsistentHashingMessage.class);
        logger.info("【Redis 订阅】网关收到 WebSocket 实例变化消息: {}", consistentHashingMessage);
        String upOrDown = consistentHashingMessage.getContent();
        // 实例的标识：IP
        String serverIp = consistentHashingMessage.getServerIp();
        logger.info("【哈希环】该实例上线之前为 {}, 稍后将更新...", JSON.toJSONString(consistentHashRouter.getRing()));
        if (HashRingConstant.SERVER_UP_MESSAGE.equalsIgnoreCase(upOrDown)) {
            // 实例上线, 但 Nacos 可能尚未发现服务，此处再等 Nacos 获取到最新服务列表
            Thread.sleep(3000);
            // 向 Hash 环添加 node
            ServiceNode serviceNode = new ServiceNode(serverIp);
            consistentHashRouter.addNode(serviceNode, HashRingConstant.VIRTUAL_COUNT);
        }
        if (HashRingConstant.SERVER_DOWN_MESSAGE.equalsIgnoreCase(upOrDown)) {
            // 实例下线, 服务端已经立刻主动断连，网关也要移除掉对应节点
            ServiceNode serviceNode = new ServiceNode(serverIp);
            consistentHashRouter.removeNode(serviceNode);
        }
        // 将最新的哈希环放到 Redis
        SortedMap<Long, VirtualNode<ServiceNode>> ring = consistentHashRouter.getRing();
        ring.keySet().forEach(e->{
            try {
                VirtualNode<ServiceNode> node = ring.get(e);
                logger.info("【添加节点】key:{}, value:{}, key:{}, value:{}", e, ring.get(e), ring.get(e).getKey(), ring.get(e).getPhysicalNode());
                redisTemplate.opsForHash().put(HashRingConstant.HASH_RING_REDIS, String.valueOf(e), objectMapper.writeValueAsString(node));
            } catch (JsonProcessingException ex) {
                ex.printStackTrace();
            }
        });
        logger.info("【哈希环】实例上线之后为 {}", JSON.toJSONString(ring));
    }

}
