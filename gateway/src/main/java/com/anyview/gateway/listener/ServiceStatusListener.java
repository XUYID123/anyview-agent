package com.anyview.gateway.listener;


import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import com.alibaba.cloud.nacos.NacosServiceManager;
import com.alibaba.nacos.api.naming.NamingService;
import com.alibaba.nacos.api.naming.listener.NamingEvent;
import com.alibaba.nacos.api.naming.pojo.Instance;
import com.alibaba.nacos.common.utils.ConcurrentHashSet;
import com.anyview.constants.HashRingConstant;
import com.anyview.gateway.config.HashLoadBalanceProperties;
import com.anyview.gateway.server.ServiceNode;
import com.anyview.hashring.ConsistentHashRouter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RefreshScope
public class ServiceStatusListener implements InitializingBean {

    @Resource
    private HashLoadBalanceProperties hashLoadBalanceProperties;

    @Resource
    private NacosServiceManager nacosServiceManager;

    @Resource
    private NacosDiscoveryProperties nacosDiscoveryProperties;

    /**
     * key:服务名 value：InstanceId
     */
    private static Map<String, Set<String>> cache = new ConcurrentHashMap<>();

    private ConsistentHashRouter<ServiceNode> consistentHashRouter;

    public ServiceStatusListener(ConsistentHashRouter<ServiceNode> consistentHashRouter) {
        this.consistentHashRouter = consistentHashRouter;
    }

    public ConsistentHashRouter<ServiceNode> getRouter() {
        return consistentHashRouter;
    }

    @PreDestroy
    public void preDestroy() {
        log.info("preDestroy....");
    }

    /**
     * 初始化监听服务上下线
     *
     * @throws Exception
     */
    @Override
    public void afterPropertiesSet() throws Exception {
        log.info("afterPropertiesSet........");
        NamingService naming = nacosServiceManager.getNamingService(nacosDiscoveryProperties.getNacosProperties());
        List<HashLoadBalanceProperties.Service> services = hashLoadBalanceProperties.getServices();
        log.info("需要监控的服务数:{}", services.size());
        for (HashLoadBalanceProperties.Service service : services) {
            naming.subscribe(service.getName(), event -> {

                List<Instance> instances = ((NamingEvent) event).getInstances();
                String serviceName = ((NamingEvent) event).getServiceName();

                if (!cache.containsKey(serviceName)){
                    cache.put(serviceName,new ConcurrentHashSet<>());
                }

                int cacheInstancesNum = cache.get(serviceName).size();

                if(instances.size() < cacheInstancesNum) {
                    log.info("{}服务下线，当前节点数：{}，下线节点数：{}", serviceName, cacheInstancesNum, cacheInstancesNum - instances.size());
                    for (String cacheInstanceId : cache.get(serviceName)) {
                        boolean isDown = true;
                        for (Instance instance : instances) {
                            if (instance.getInstanceId().equals(cacheInstanceId)) {
                                isDown = false;
                                break;
                            }
                        }
                        if (isDown) {
                            cache.get(serviceName).remove(cacheInstanceId);
                            for (String cacheInstanceId1 : cache.get(serviceName)) {
                                log.info(cacheInstanceId1);
                            }
                            log.info("【服务下线】服务id为：{}", cacheInstanceId);
                            ServiceNode serviceNode = new ServiceNode(cacheInstanceId);
                            consistentHashRouter.removeNode(serviceNode);
                        }
                    }
                }else if (instances.size() > cacheInstancesNum){
                    log.info("{}服务上线，当前节点数：{}，新增节点数：{}", serviceName, cacheInstancesNum, instances.size() - cacheInstancesNum);
                    for (Instance instance : instances) {
                        boolean isUp = true;
                        for (String cacheInstanceId : cache.get(serviceName)) {
                            if (cacheInstanceId.equals(instance.getInstanceId())) {
                                isUp = false;
                                break;
                            }
                        }
                        if (isUp) {
                            cache.get(serviceName).add(instance.getInstanceId());
                            for (String cacheInstanceId1 : cache.get(serviceName)) {
                                log.info(cacheInstanceId1);
                            }
                            log.info("【服务上线】服务id为：{}", instance.getInstanceId());
                            ServiceNode serviceNode = new ServiceNode(instance.getInstanceId());
                            // 获取权重，默认哈希环中虚拟节点的数量为10，根据权重调整虚拟节点的数量
                            double weight = instance.getWeight();
                            consistentHashRouter.addNode(serviceNode, (int)(HashRingConstant.VIRTUAL_COUNT * weight));
                        }
                    }
                }

            });
        }
    }
}
