package com.anyview.exam.constants;

import java.util.UUID;

/**
 * @author Makonike
 * @date 2022-02-12 0:18
 **/
public class RabbitMqConstants {

    /** 延迟队列的交换机名 **/
    public static final String DELAYED_EXCHANGE_NAME = "delayed.exchange";

    /** 广播队列 **/
    public static final String FANOUT_QUEUE_NAME = "fanout.queue";

    /** 广播交换机 **/
    public static final String FANOUT_EXCHANGE_NAME = "fanout.exchange";

    /** 唯一id标识 **/
    public static final String FANOUT_APP_ID;

    /** 答题通过后通知的直接队列 **/
    public static final String DIRECT_QUESTION_QUEUE = "direct.queue";

    /** 直接交换机 **/
    public static final String DIRECT_QUESTION_EXCHANGE = "direct.exchange";

    /** 答题通过后通知的路由 **/
    public static final String DIRECT_QUESTION_ROUTING_KEY = "direct.routing-key";

    static {
        FANOUT_APP_ID = UUID.randomUUID().toString().substring(0, 5);
    }
}
