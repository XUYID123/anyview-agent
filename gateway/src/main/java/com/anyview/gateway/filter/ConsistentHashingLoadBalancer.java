package com.anyview.gateway.filter;

import com.anyview.constants.HashRingConstant;
import com.anyview.dto.UserInfo;
import com.anyview.gateway.config.HashLoadBalanceProperties;
import com.anyview.gateway.server.ServiceNode;
import com.anyview.hashring.ConsistentHashRouter;
import com.anyview.utils.JwtUtil;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.client.loadbalancer.reactive.DefaultResponse;
import org.springframework.cloud.client.loadbalancer.reactive.Request;
import org.springframework.cloud.client.loadbalancer.reactive.Response;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.cloud.loadbalancer.core.NoopServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.core.ReactorServiceInstanceLoadBalancer;
import org.springframework.cloud.loadbalancer.core.RoundRobinLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.http.server.PathContainer;
import org.springframework.util.MultiValueMap;
import org.springframework.util.ObjectUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.List;
import java.util.Optional;

/**
 * Websocket负载均衡器
 * @author Makonike
 * @date 2022-10-05 20:51
 **/
public class ConsistentHashingLoadBalancer implements ReactorServiceInstanceLoadBalancer {

    private static final Logger logger = LoggerFactory.getLogger(ConsistentHashingLoadBalancer.class);

    final ConsistentHashRouter<ServiceNode> consistentHashRouter;
    final DiscoveryClient discoveryClient;
    final HashLoadBalanceProperties hashLoadBalanceProperties;
    private final ObjectProvider<ServiceInstanceListSupplier> serviceInstanceListSupplierProvider;

    public ConsistentHashingLoadBalancer(ObjectProvider<ServiceInstanceListSupplier> serviceInstanceListSupplierProvider,
                                         ConsistentHashRouter<ServiceNode> consistentHashRouter,
                                         DiscoveryClient discoveryClient,
                                         HashLoadBalanceProperties webSocketProperties) {
        this.serviceInstanceListSupplierProvider = serviceInstanceListSupplierProvider;
        this.consistentHashRouter = consistentHashRouter;
        this.discoveryClient = discoveryClient;
        this.hashLoadBalanceProperties = webSocketProperties;
    }


    @Override
    @SuppressWarnings("deprecation")
    public Mono<Response<ServiceInstance>> choose(Request request) {
        ServerWebExchange exchange = (ServerWebExchange) request.getContext();
        URI originalUrl = (URI) exchange.getAttributes().get(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
        String instancesId = originalUrl.getHost();
        String originalUrlPath = originalUrl.getPath();

        Optional<HashLoadBalanceProperties.Service> optionalService = hashLoadBalanceProperties.getServices()
                        .stream()
                        .filter(service -> service.getName().equals(instancesId))
                        .findFirst();
        long count = optionalService.map(service -> service.getPath().stream()
                        .filter(path -> originalUrlPath.contains(path))
                        .count())
                        .orElse(0L);

        if (count > 0L) {
            // 从请求头中获取eid
            String eid = exchange.getRequest().getHeaders().getFirst("eid");
            if (StringUtils.isBlank(eid)) {
                // 没有eid轮询选择一个服务
                return choose();
            }
            if (null != this.serviceInstanceListSupplierProvider) {
                // 使用eid进入哈希环负载均衡
                ServiceInstanceListSupplier supplier = serviceInstanceListSupplierProvider.getIfAvailable(NoopServiceInstanceListSupplier::new);
                return (supplier.get()).next().map(list -> getServiceInstanceByEid(eid, instancesId));
            }
        }
        return choose();
    }

    @Override
    @SuppressWarnings("deprecation")
    public Mono<Response<ServiceInstance>> choose() {
        logger.debug("【RoundRobin】不需要一致性哈希负载均衡");
        RoundRobinLoadBalancer roundRobinLoadBalancer = new RoundRobinLoadBalancer(serviceInstanceListSupplierProvider, hashLoadBalanceProperties.getServices().get(0).getName());
        return roundRobinLoadBalancer.choose();
    }

    /**
     * XDB模块一致性哈希：根据 eid 来查询对应的节点
     * @param hashKey     题目eid
     * @param instancesId 服务名
     * @return 服务实例的 Response
     */
    @SuppressWarnings("deprecation")
    private Response<ServiceInstance> getServiceInstanceByEid(final String hashKey, String instancesId) {
        ServiceNode serviceNode = consistentHashRouter.routeNode(hashKey);
        if (null != serviceNode) {
            // 获取当前注册中心的实例
            List<ServiceInstance> instances = discoveryClient.getInstances(instancesId);
            for (ServiceInstance instance : instances) {
                // 如果 userId 映射后的真实节点的 IP 与某个实例 IP 一致，就转发
                logger.info("instance:{}, serviceNode:{}", instance.getHost(), serviceNode.getKey());
                if (instance.getHost().equals(serviceNode.getKey())) {
                    logger.debug("当前客户端[{}]匹配到真实节点 {}", hashKey, serviceNode.getKey());
                    return new DefaultResponse(instance);
                }
            }
        }
        logger.warn("网关监测到当前无哈希环, 即无 XDB 服务实例，尝试取第一个实例，可能为 null");
        return new DefaultResponse(discoveryClient.getInstances(instancesId).get(0));
    }

    /**
     * 从 WS/HTTP 请求 中获取待哈希字段 userId
     *
     * @param exchange 请求上下文
     * @return userId，可能为空
     */
    protected static String getUserIdFromRequest(ServerWebExchange exchange) {
        URI originalUrl = (URI) exchange.getAttributes().get(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
        String urKey = null;
        if (originalUrl.getPath().startsWith(HashRingConstant.WEBSOCKET_ENDPOINT_PATH)) {
            // ws: "lb://websocket-server/connect/1" 获取这里面的最后一个路径参数 userId: 1
            List<PathContainer.Element> elements = exchange.getRequest().getPath().elements();
            PathContainer.Element lastElement = elements.get(elements.size() - 1);
            UserInfo currentUser = JwtUtil.getCurrentUser(lastElement.value());
            urKey = currentUser.getRoleId() + "-" + currentUser.getId();
            logger.debug("【网关负载均衡】WebSocket 获取到 roleId-userId: {}", urKey);
        } else {
            // 前提：websocket http 服务 userId 放在 query 中
            // rest: "lb://websocket-server/send?userId=1&message=text"
            MultiValueMap<String, String> queryParams = exchange.getRequest().getQueryParams();
            List<String> userIds = queryParams.get(HashRingConstant.KEY_TO_BE_HASHED);
            if (null != userIds && !userIds.isEmpty()) {
                urKey = userIds.get(0);
                logger.debug("【网关负载均衡】HTTP 获取到 roleId-userId: {}", urKey);
            }
        }
        return urKey;
    }
}
