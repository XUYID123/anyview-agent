package com.anyview.gateway.constant;

/**
 * 没有什么特殊含义的字符串常量类
 *
 * @author wjh
 * @date 2021/11/22 21:51
 * @Package com.anyview.gateway.constant
 */
public class StringConstant {


    /** String：websocket */
    public static final String STRING_WEBSOCKET = "websocket";

    /** String：token */
    public static final String STRING_TOKEN = "token";

    //   以下是用于刷新用户在线状态的，详见exam模块

    /** 存储检测学生在线状态的延迟任务zSet-key **/
    public static final String Z_SET_KEY_FOR_ONLINE_TIME_CHECK = "delay:OnLineTokenCheck";

    /** 滞留时间 有效时长 30分钟 */
    public static final Integer TOKEN_LIVE_TIME = 30 * 60 * 1000;

    /** 延迟队列的交换机名 **/
    public static final String DELAYED_EXCHANGE_NAME = "delayed.exchange";

    /** 延迟队列（学生在线状态检测）的路由名 **/
    public static final String DELAYED_ROUTING_KEY_FOR_ONLINE_TIME_CHECK = "delayed.routing.online";
}
