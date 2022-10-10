package com.anyview.gateway.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.anyview.constants.HashRingConstant;
import com.anyview.gateway.filter.CustomReactiveLoadBalanceFilter;
import com.anyview.gateway.server.ServiceNode;
import com.anyview.hashring.ConsistentHashRouter;
import com.anyview.hashring.VirtualNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.gateway.config.LoadBalancerProperties;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 关于websocket哈希环的配置类
 * 用于初始化哈希环和路由配置
 * @author Makonike
 * @date 2022-10-05 17:20
 **/
@Configuration
public class HashRingConfig {
    private static final Logger logger = LoggerFactory.getLogger(HashRingConfig.class);

    final RedisTemplate<String, Object> redisTemplate;

    final WebSocketProperties websocketProperties;

    private final LoadBalancerClientFactory clientFactory;

    private static ObjectMapper objectMapper = new ObjectMapper();

    public HashRingConfig(@Qualifier("redisTemplate1") RedisTemplate<String, Object> redisTemplate,
                          WebSocketProperties websocketProperties,
                          LoadBalancerClientFactory clientFactory) {
        this.redisTemplate = redisTemplate;
        this.websocketProperties = websocketProperties;
        this.clientFactory = clientFactory;
    }

    /**
     * @param client                 负载均衡客户端
     * @param loadBalancerProperties 负载均衡配置
     * @param consistentHashRouter   {@link #init() init方法}注入，此处未使用构造注入（会产生循环依赖）
     * @param discoveryClient        服务发现客户端
     * @return 注入自定义的 Reactive 过滤器 Bean 对象
     */
    @Bean
    public CustomReactiveLoadBalanceFilter customReactiveLoadBalanceFilter(LoadBalancerClient client,
                                                                           LoadBalancerProperties loadBalancerProperties,
                                                                           ConsistentHashRouter<ServiceNode> consistentHashRouter,
                                                                           DiscoveryClient discoveryClient) {
        logger.debug("初始化 自定义响应式负载均衡器: {}, {}", client, loadBalancerProperties);
        return new CustomReactiveLoadBalanceFilter(clientFactory, loadBalancerProperties,
                consistentHashRouter, discoveryClient, websocketProperties);
    }

    @Bean
    public ConsistentHashRouter<ServiceNode> init() {
        // 先从 Redis 中获取哈希环(网关集群)
        final Map<Object, Object> ring = redisTemplate.opsForHash().entries(HashRingConstant.HASH_RING_REDIS);
        // 获取环中的所有真实节点
        logger.info("ring:{}", ring);
        List<ServiceNode> serviceNodes = new ArrayList<>();
        for (Object key : ring.keySet()) {
            logger.info("key:{}", ring.get(key));
            try {
                VirtualNode<ServiceNode> virtualNode = objectMapper.readValue((String)ring.get(key), new TypeReference<VirtualNode<ServiceNode>>(){});
                logger.info("virtualNode:{}", virtualNode);
                ServiceNode physicalNode = virtualNode.getPhysicalNode();
                serviceNodes.add(physicalNode);
            } catch (JsonProcessingException e) {
                e.printStackTrace();
            }
        }
        ConsistentHashRouter<ServiceNode> consistentHashRouter = new ConsistentHashRouter<>(serviceNodes, HashRingConstant.VIRTUAL_COUNT);
        logger.debug("初始化 ConsistentHashRouter: {}", consistentHashRouter);
        return consistentHashRouter;
    }

}
