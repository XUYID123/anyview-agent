package com.anyview.user.utils;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.RedisKeys;
import com.anyview.dto.AnyviewRole;
import com.anyview.dto.User;
import com.anyview.entity.Manager;
import com.anyview.entity.Teacher;
import com.anyview.user.provider.BeanProvider;
import com.anyview.utils.JsonUtil;
import org.springframework.data.redis.core.HashOperations;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * user模块的Redis工具
 * @author pyc
 * @date 2020/11/16 11:28
 */
public abstract class RedisUtil {

	/**
	 * 普通保存
	 * @param key
	 * @param text
	 */
	public static void set(
			String key,
			String text
	) {
		BeanProvider.stringRedisTemplate.opsForValue().set(Objects.requireNonNull(key), text);
	}

	/**
	 * 普通保存
	 * @param key
	 * @param obj
	 */
	public static void set(
			String key,
			Object obj
	) {
		set(key, JsonUtil.toJson(obj));
	}

	/**
	 * 普通获取
	 * @param key
	 * @return
	 */
	public static String get(String key) {
		return BeanProvider.stringRedisTemplate.opsForValue().get(Objects.requireNonNull(key));
	}

	/**
	 * 有过期时间的保存操作
	 * @param key
	 * @param text
	 * @param timeout
	 * @param unit
	 */
	public static void set(
			String key,
			String text,
			long timeout,
			TimeUnit unit
	) {
		BeanProvider.stringRedisTemplate.opsForValue().set(Objects.requireNonNull(key), text, timeout, unit);
	}

	/**
	 * 设置这个用户的在线状态
	 * <ol>
	 *     <li>user必须要含有roleId和id</li>
	 *     <li>如果设置为在线 , 需要 lastLoginDate</li>
	 * </ol>
	 * @param user
	 * @param isSetOnline 是否在线
	 * @return
	 */
	@SuppressWarnings("all")
	public static boolean setLoginStatus(
			User user,
			boolean isSetOnline
	) {
		if (isSetOnline) {
			// 如果设置为在线状态 , 还需要同时设置Hash里的最后一次登录时间
			setLastLoginDateInRedis(user);
		}
		// 更新bitmap里的在线状态
		return BeanProvider.stringRedisTemplate.opsForValue().setBit(RedisKeys.getLoginBitmapRedisKey(user), Objects.requireNonNull(user.getId()), isSetOnline);
	}

	/**
	 * 设置这个用户的最后一次登录时间
	 * @param user
	 */
	private static void setLastLoginDateInRedis(User user) {
		BeanProvider.stringRedisTemplate.opsForHash().put(RedisKeys.LOGIN_DATE_HASH_KEY, RedisKeys.getRedisHashKey(user), String.valueOf(user.getLastLoginTime()));
	}

	/**
	 * 获取这个用户的最后一次登录时间
	 * @param user
	 * @return
	 */
	public static Long getLastLoginTimeInRedis(User user) {
		HashOperations<String, String, String> hashOperations = BeanProvider.stringRedisTemplate.opsForHash();
		return Long.parseLong(Objects.requireNonNull(hashOperations.get(RedisKeys.LOGIN_DATE_HASH_KEY, RedisKeys.getRedisHashKey(user))));
	}

}
