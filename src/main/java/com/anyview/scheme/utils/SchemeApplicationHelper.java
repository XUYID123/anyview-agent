package com.anyview.scheme.utils;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.User;
import com.anyview.dto.UserInfo;
import com.anyview.scheme.provider.BeanProvider;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * 全局工具
 * @author pyc
 * @date 2020/11/16 11:58
 */
@Component
public class SchemeApplicationHelper {

	/**
	 * 从当前线程获取UserInfo对象
	 * @return
	 */
	public static UserInfo getCurrentUserInfo() {
		return CurrentUserInfo.get();
	}

	/**
	 * 设置当前线程的UserInfo对象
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
