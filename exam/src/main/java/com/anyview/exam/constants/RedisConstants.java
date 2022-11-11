package com.anyview.exam.constants;

/**
 * @author Makonike
 * @date 2021-11-30 11:48
 **/
public class RedisConstants {

    /**
     * 做题时长时长
     * key后缀+userId
     * value存储学生答案id和时间戳用;分隔
     */
    public static final String QUESTION_TIME_CHECK = "QuestionTimeCheck";

    /** 做题时长锁前缀 */
    public static final String QUESTION_TIME_CHECK_LOCK_KEY = "401.lock";

    /** 在线时长锁前缀 */
    public static final String ONLINE_TIME_CHECK_LOCK_KEY = "400.lock";

    /**
     * 学生的在线时长
     * key   roleId-userId
     * value 存储时间戳
     */
    public static final String ONLINE_TIME_CHECK = "OnLineTimeCheck";

    /** 练习改变状态锁前缀 */
    public static final String PRACTICE_STATUS_CHANGE_LOCK_KEY = "practiceStatusChange.lock";

    /**
     * 做题计时的锁存活时长
     * 防止死锁
     */
    public static final long LOCK_KEY_TIME = 2L;

    /** 滞留时间 有效时长 30分钟 */
    public static final Integer TOKEN_LIVE_TIME = 30 * 60 * 1000;

    /**
     * 计划是使用
     * 1. 每5mins执行一次清扫任务，将空闲时间标记为2mins，进行清扫
     * 2. 可能会oom
     * TODO: 当大量压力测试时，由于清扫时间过长，可能会导致session堆积过量
     * 需要有一个探针去探测session总量，及时的进行清除, 或者说与gateway沟通拒绝ws连接
     */
    public static final Integer FLUSH_CLEAN_SESSION_TIME = 2 * 60 * 1000;

    /** 无特殊意义 */
    public static final String LOCK_KEY_VALUE = "1";

    /** exam channel监听信息调用的相关方法 */
    public static final String EXAM_REDIS_LISTENER_METHOD = "examRedisMsg";

    /** question pass channel监听信息调用的相关方法 */
    public static final String QUESTION_PASS_LISTENER_METHOD = "questionPassMsg";

    /** 存储检测学生在线状态的延迟任务zSet-key **/
    public static final String Z_SET_KEY_FOR_ONLINE_TIME_CHECK = "delay:OnLineTokenCheck";

    /** 存储检测练习结束状态的延迟任务zSet-key **/
    public static final String Z_SET_KEY_FOR_PRACTICE = "delay:practiceFinishStatus";

    /** 通用缓存：5mins */
    public static final long COMMON_CACHE_TIME = 5 * 1000;

}
