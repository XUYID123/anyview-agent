package com.anyview.exercise.service.constant;

/**
 * exercise、score table的分数状态
 */
public class ManualStatusConstant {

    /**
     * 初始状态null
     */
    public static final Integer STATUS_NULL = null;

    /**
     * 自动评分状态
     */
    public static final Integer STATUS_AUTO = 0;

    /**
     * 被手动评分状态
     */
    public static final Integer STATUS_MANUAL = 1;

    /**
     * ！！！目前只可用于exercise
     * score table被手动评分，exercise不可评分状态
     */
    public static final Integer STATUS_NON_EDITABLE = 2;

}
