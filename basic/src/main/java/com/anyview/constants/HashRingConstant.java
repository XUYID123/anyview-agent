package com.anyview.constants;

/**
 * @author Makonike
 * @date 2022-10-05 17:01
 **/
public class HashRingConstant {
    /** websocket服务状态变化 **/
    public static final String REDIS_TOPIC_CHANNEL = "server-change";

    /** 哈希环在redis中存储的key **/
    public static final String HASH_RING_REDIS = "ring";

    /** websocket服务上线状态 **/
    public static final String SERVER_UP_MESSAGE = "UP";

    /** websocket服务下线状态 **/
    public static final String SERVER_DOWN_MESSAGE = "DOWN";

    /** 虚拟节点数 **/
    public static final Integer VIRTUAL_COUNT = 10;

    /** 存储客户端用户id的key **/
    public static final String KEY_TO_BE_HASHED = "userId";

    /** 广播websocket集群的交换机 **/
    public static final String FANOUT_EXCHANGE_NAME = "websocket-cluster-exchange";

    /** websocket入口地址 **/
    public static final String WEBSOCKET_ENDPOINT_PATH = "/websocket";

}
