package com.anyview.test.utils;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.UserInfo;
import org.springframework.stereotype.Component;

/**
 * 全局工具
 *
 * @author pyc
 * @date 2020/11/16 11:58
 */
@Component
public class TestApplicationHelper {

    /**
     * 从当前线程获取UserInfo对象
     *
     * @return
     */
    public static UserInfo getCurrentUserInfo() {
        return CurrentUserInfo.get();
    }

    /**
     * 设置当前线程的UserInfo对象
     *
     * @param userInfo
     */
    public static void setCurrentUserInfo(UserInfo userInfo) {
        CurrentUserInfo.set(userInfo);
    }

    /**
     * 移除当前线程的UserInfo对象
     */
    public static void removeCurrentUserInfo() {
        CurrentUserInfo.remove();
    }

}
