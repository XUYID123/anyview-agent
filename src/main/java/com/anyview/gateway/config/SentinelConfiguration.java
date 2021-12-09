package com.anyview.gateway.config;

import com.alibaba.csp.sentinel.adapter.gateway.common.SentinelGatewayConstants;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiDefinition;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiPathPredicateItem;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiPredicateItem;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.GatewayApiDefinitionManager;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayFlowRule;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayParamFlowItem;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayRuleManager;
import com.alibaba.csp.sentinel.adapter.gateway.sc.SentinelGatewayFilter;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.GatewayCallbackManager;
import com.alibaba.csp.sentinel.adapter.gateway.sc.exception.SentinelGatewayBlockExceptionHandler;
import com.anyview.gateway.constant.StringConstant;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.reactive.result.view.ViewResolver;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;

/**
 * sentinel限流的配置，官方文档：https://sentinelguard.io/zh-cn/docs/api-gateway-flow-control.html
 *
 * @author wjh
 * @date 2021/11/26 19:12
 * @Package com.anyview.gateway.config
 */
@Configuration
public class SentinelConfiguration {
    /**
     * 路由id数组
     */
    private static final String[] ROUTE_IDS =
            {"pdb_routh", "gdb_routh1", "gdb_routh2", "exam_routh", "scheme_routh", "user_routh", "exercise_routh"};

    private final List<ViewResolver> viewResolvers;

    @Resource
    private ServerCodecConfigurer serverCodecConfigurer;

    public SentinelConfiguration(ObjectProvider<List<ViewResolver>> viewResolversProvider) {
        this.viewResolvers = viewResolversProvider.getIfAvailable(Collections::emptyList);
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public SentinelGatewayBlockExceptionHandler sentinelGatewayBlockExceptionHandler() {
        // Register the block exception handler for Spring Cloud Gateway.
        return new SentinelGatewayBlockExceptionHandler(viewResolvers, serverCodecConfigurer);
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public GlobalFilter sentinelGatewayFilter() {
        return new SentinelGatewayFilter();
    }

    /**
     * 执行各种初始化
     */
    @PostConstruct
    public void doInit() {
        initGatewayRules();
        initCustomizedApis();
        initBlockHandlers();
    }

    /**
     * 初始化限流规则
     */
    private void initGatewayRules() {
        /*设置限流规则
         * resource：资源名称，可以是网关中的 route 名称或者用户自定义的 API 分组名称。
         * resourceMode：规则是针对 API Gateway 的 route（RESOURCE_MODE_ROUTE_ID）还是用户在 Sentinel 中定义的 API 分组（RESOURCE_MODE_CUSTOM_API_NAME），默认是 route。
         * grade：限流指标维度，同限流规则的 grade 字段。
         * count：限流阈值
         * intervalSec：统计时间窗口，单位是秒，默认是 1 秒。
         * controlBehavior：流量整形的控制效果，同限流规则的 controlBehavior 字段，目前支持快速失败和匀速排队两种模式，默认是快速失败。
         * burst：应对突发请求时额外允许的请求数目。
         * maxQueueingTimeoutMs：匀速排队模式下的最长排队时间，单位是毫秒，仅在匀速排队模式下生效。
         */
        Set<GatewayFlowRule> rules = new HashSet<>();

        //这里暂时规定每个微服务对于同一个用户的允许承受qps都相同，后续需要根据各个微服务的具体情况而改变其qps
        for (String routeId : ROUTE_IDS) {
            //根据路由id（ROUTE_IDS[index]）限流，总体效果：“同一个用户”1s内允许访问ROUTE_IDS[index]路由的服务的访问量为Count
            rules.add(new GatewayFlowRule(routeId)
                    .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_ROUTE_ID)
                    //暂定每个微服务对于一个用户而言qps=10
                    .setCount(10)
                    .setIntervalSec(1)
                    .setParamItem(new GatewayParamFlowItem()
                            .setParseStrategy(SentinelGatewayConstants.PARAM_PARSE_STRATEGY_HEADER)
                            //限流关键字key：请求头token
                            .setFieldName(StringConstant.STRING_TOKEN))
            );
        }

        //针对在 Sentinel 中定义的 API 分组（RESOURCE_MODE_CUSTOM_API_NAME）---- 整体限流在统计每天的qps后再进行
//        rules.add(new GatewayFlowRule("total")
//                .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME)
//                //anyview系统在1s内只允许接收
//                .setCount(1)
//                .setIntervalSec(1)
//        );

        //针对在 Sentinel 中定义的 API 分组（RESOURCE_MODE_CUSTOM_API_NAME）
        rules.add(new GatewayFlowRule("user_api_one")
                .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME)
                //该接口组中的接口，最多承受Count的qps
                .setCount(10)
                .setIntervalSec(1)
        );

        GatewayRuleManager.loadRules(rules);
    }

    /**
     * 初始化自定义API限流分组，对于高qps的具体接口可以在这里进行QPS更小的限流
     * 1.定义分组
     * 2.对小组配置限流规则
     */
    private void initCustomizedApis() {
        Set<ApiDefinition> definitions = new HashSet<>();

        //整体限流
        ApiDefinition api0 = new ApiDefinition("total")
                .setPredicateItems(new HashSet<ApiPredicateItem>() {{
                    add(new ApiPathPredicateItem().setPattern("/**")
                            .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_PREFIX));
                }});

        //user-service限流小组1
        ApiDefinition api1 = new ApiDefinition("user_api_one")
                .setPredicateItems(new HashSet<ApiPredicateItem>() {{
                    add(new ApiPathPredicateItem().setPattern("/user-service/sendAuthCode")
                            .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_PREFIX));
                }});

        //整体限流服务通知sentinel
        definitions.add(api0);
        //将小组通知给sentinel
        definitions.add(api1);

        GatewayApiDefinitionManager.loadApiDefinitions(definitions);
        //然后在initGatewayRules方法中rule.add添加限流规则
    }

    /**
     * 自定义限流异常处理器
     */
    private void initBlockHandlers() {
        BlockRequestHandler blockRequestHandler = (serverWebExchange, throwable) -> {
            Map<String, String> result = new HashMap<>(4);
            result.put("code", String.valueOf(HttpStatus.TOO_MANY_REQUESTS.value()));
            result.put("message", HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase());
            return ServerResponse.status(HttpStatus.TOO_MANY_REQUESTS)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(BodyInserters.fromValue(result));
        };

        // 加载自定义限流异常处理器
        GatewayCallbackManager.setBlockHandler(blockRequestHandler);
    }

}



