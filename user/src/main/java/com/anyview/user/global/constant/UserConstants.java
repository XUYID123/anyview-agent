package com.anyview.user.global.constant;

/**
 * 用户相关常量
 * @author 小呆毛
 */
public class UserConstants {

    /**
     * 邮箱验证码redis键前缀
     */
    public static final String AUTH_CODE = "authCode:";

    /**
     * 用户邮箱验证码redis键后缀
     * redis键形式为 email + 后缀
     */
    public static final String UPDATE_PWD_CHECK_CODE = "UPDATE_PWD_CHECK_CODE";

    /**
     * 用户忘记密码邮箱验证码redis键后缀
     * redis键形式为 email + 后缀
     */
    public static final String FORGET_PWD_CHECK_CODE = "FORGET_PWD_CHECK_CODE";

}
