package com.anyview.user.service;

import com.anyview.dto.ResultDto;
import com.anyview.dto.User;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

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

    /**
     * 用户登陆
     * @param roleId 角色id
     * @param schoolId 学校id
     * @param username 用户名
     * @param password 密码
     * @param request 请求
     * @return 统一返回
     */
    ResultDto<?> login(Long roleId, Long schoolId, String username, String password, HttpServletRequest request);


    ResultDto getTargetStudentIP(List<Integer> list);

}