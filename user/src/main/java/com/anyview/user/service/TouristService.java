package com.anyview.user.service;

import com.anyview.entity.TouristCode;
import com.anyview.service.BaseService;

import java.util.Date;

/**
 * @author ou`zi`ming
 * @date 2024年06月03日18时
 * discription
 */
public interface TouristService extends BaseService<Integer, TouristCode> {
    /**
     *
     * @param num 添加的数量
     * @param numOfaClass 一个班级的数量
     * @param pressId 出版社id
     * @param bid 书本id
     * @param userId 用户id
     * @return 成功插入数据的数量
     */
    long addTouristCode(int num, int numOfaClass, int pressId, long bid, long userId, int lifespan);

    /**
     * 查询算法序号
     * @param str 算法序列
     * @return
     */
    boolean checkTouristCode(String str);

    /**
     * 散客注册
     * @param username 用户名（用于登录）
     * @param name 昵称
     * @param password 密码
     * @param checkPassword 二次密码
     * @param email 邮箱
     * @param sex 性别
     * @param authCode 验证码
     * @param touristCode 散客码
     * @return 是否注册成功（1-成功，0-失败）
     */
    int touristRegister(String username, String name, String password, String checkPassword, String email, String sex, String authCode, String touristCode);

}
