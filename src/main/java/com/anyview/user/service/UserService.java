package com.anyview.user.service;

import com.anyview.dto.User;

/**
 * @author dada
 * @date 2021/4/9-11:55
 */
public interface UserService {

    /**
     * 用户退出
     */
    void logout();

    /**
     * 获取用户邮箱
     * @param user 用户
     * @return 用户邮箱
     */
    String getEmailIfAbsent(User user);
}