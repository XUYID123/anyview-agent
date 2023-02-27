package com.anyview.exercise.service.constant;

/**
 * @author dyr
 * @data 2022/3/6
 * @apiNote
 */
public class MqConstant{


    //向代码库发送消息的对列，交换机和RouteKey
    public  static  final String SIMPLE_QUEUE_NAME="codeBase.queue";

    //复杂度检测队列
    public static final String COMPLEX_QUEUE_NAME = "complex.queue";

    public  static  final  String SIMPLE_EXCHANGE_NAME="direct.exchange";

    public  static  final String SIMPLE_ROUTINGKET_NAME="codeBase.Routing";

}
