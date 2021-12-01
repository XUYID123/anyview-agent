package com.anyview.gateway.constant;

/**
 * 没有什么特殊含义的字符串常量类
 *
 * @author wjh
 * @date 2021/11/22 21:51
 * @Package com.anyview.gateway.constant
 */
public class StringConstant {
    /**
     * String：websocket
     */
    public static final String STRING_WEBSOCKET = "websocket";
    /**
     * String：token
     */
    public static final String STRING_TOKEN = "token";

    /**
     * 存储token存活时间
     */
    public static final String ONLINE_TOKEN_CHECK = "OnLineTokenCheck";

    /**
     * 滞留时间 有效时长 30mins
     */
    public static final long TOKEN_LIVE_TIME = 30 * 60L;
}
