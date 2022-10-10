package com.anyview.gateway.server;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.HashRingConstant;
import com.anyview.gateway.config.WebSocketProperties;
import com.anyview.hashring.ConsistentHashRouter;
import com.anyview.hashring.VirtualNode;
import com.anyview.hashring.WebSocketMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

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
    final WebSocketProperties webSocketProperties;
    final RedisTemplate<String, Object> redisTemplate;
    final FanoutSender fanoutSender;
    private ConsistentHashRouter<ServiceNode> consistentHashRouter;
    private static ObjectMapper objectMapper = new ObjectMapper();


    public RedisSubscriber(DiscoveryClient discoveryClient,
                           WebSocketProperties webSocketProperties,
                           ConsistentHashRouter<ServiceNode> consistentHashRouter,
                           @Qualifier("redisTemplate1") RedisTemplate<String, Object> redisTemplate,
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
        WebSocketMessage webSocketMessage = JSON.parseObject(webSocketMessageJson, WebSocketMessage.class);
        logger.info("【Redis 订阅】网关收到 WebSocket 实例变化消息: {}", webSocketMessage);
        String upOrDown = webSocketMessage.getContent();
        // 实例的标识：IP
        String serverIp = webSocketMessage.getServerIp();
        logger.info("【哈希环】该实例上线之前为 {}, 稍后将更新...", JSON.toJSONString(consistentHashRouter.getRing()));
        if (HashRingConstant.SERVER_UP_MESSAGE.equalsIgnoreCase(upOrDown)) {
            // 实例上线, 但 Nacos 可能尚未发现服务，此处再等 Nacos 获取到最新服务列表
            Thread.sleep(3000);
            // 一个服务上线了，应当告知原本哈希到其他节点但现在路由到此节点的所有客户端断开连接
            // 为了确定是哪些客户端需要重连，可以遍历所有 userId 和哈希，筛选出节点添加前后匹配到不同真实节点的所有 userId
            // 因此，每次 WebSocket 有新连接(onOpen)的时候都有必要将 userId(+hash) 保存在 redis 中，然后在节点变动时取出
            Map<Object, Object> userIdAndHashInRedis = redisTemplate.opsForHash().entries(HashRingConstant.KEY_TO_BE_HASHED);
            logger.debug("Redis 中 userId hash : {}", userIdAndHashInRedis);
            Map<String, ServiceNode> oldUserAndServer = new ConcurrentHashMap<>(15);
            for (Object userIdObj : userIdAndHashInRedis.keySet()) {
                String userId = (String) userIdObj;
                ServiceNode oldServiceNode = consistentHashRouter.routeNode(userId);
                logger.debug("【遍历】当前客户端 [{}] 的旧节点 [{}]", userId, oldServiceNode);
                // 如果 WebSocket 实例上线之前就有了客户端的连接，重连间隙可能只有几秒，极有可能此时哈希环是空的
                // https://github.com/Lonor/websocket-cluster/issues/2
                if (null != oldServiceNode) {
                    oldUserAndServer.put(userId, oldServiceNode);
                }
            }
            // 向 Hash 环添加 node
            ServiceNode serviceNode = new ServiceNode(serverIp);
            consistentHashRouter.addNode(serviceNode, HashRingConstant.VIRTUAL_COUNT);
            // 添加了 node 之后就可能有部分 userId 路由到的真实服务节点发生变动
            List<String> userIdClientsToReset = new ArrayList<>();
            for (Map.Entry<String, ServiceNode> entry : oldUserAndServer.entrySet()) {
                ServiceNode newServiceNode = consistentHashRouter.routeNode(entry.getKey());
                logger.debug("【遍历】当前客户端 [{}] 的新节点 [{}]", entry.getKey(), newServiceNode);
                // 同一 userId 路由到的真实服务节点前后可能会不一样, 把这些 userId 筛选出来
                if (!newServiceNode.getKey().equals(entry.getValue().getKey())) {
                    userIdClientsToReset.add(entry.getKey());
                    logger.info("【哈希环更新】客户端在哈希环的映射服务节点发生了变动: [{}]: [{}] -> [{}]", entry.getKey(), entry.getValue(), newServiceNode);
                }
            }
            // 通知部分客户端断开连接, 可以发一个全局广播让客户端断开，也可以服务端主动断开，其实就是这些客户端都要自动连接上新的实例
            fanoutSender.send(userIdClientsToReset);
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
