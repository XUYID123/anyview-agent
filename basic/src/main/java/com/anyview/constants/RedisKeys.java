package com.anyview.constants;

import com.anyview.dto.User;
import com.anyview.dto.UserInfo;

import java.util.Objects;

/**
 * @Author CZM
 * @create 2020/11/18
 */
public class RedisKeys {
	/**
	 * 这个是BitMap的前缀,
	 */
	public static final String BITMAP_KEY_PERFIX = "LoginBitMap_";

	/**
	 * 用户最后一次登录时间的缓存, 使用Hash保存
	 */
	public static final String LOGIN_DATE_HASH_KEY = "LastLoginDateHash";

	/**
	 * 学生的token缓存
	 */
	public static final String STUDENT_LOGIN_TOKEN_HASH_KEY = "StudentLastLoginTokenHash";

	public static final String STUDENT_OPERATION_KEY_PERFIX = "operation:";

	public static final String STUDENT_OPERATION_DEBUG_KEY_PERFIX = "debug:";

	public static final String STUDENT_OPERATION_COMPILE_KEY_PERFIX = "compile:";

	public static final String STUDENT_OPERATION_RUN_KEY_PERFIX = "run:";

	/**
	 * 获取这个用户在Hash里面的位置
	 * 
	 * @param user
	 * @return
	 */
	public static String getRedisHashKey(UserInfo user) {
		return user.getRoleId() + "_" + user.getId();
	}

	/**
	 * 获取这个用户所属的bitmap的key
	 * 
	 * @param user 最好是从数据库中获取的
	 * @return
	 */
	public static String getLoginBitmapRedisKey(User user) {
		return getLoginBitmapRedisKey(user.getRoleId());
	}

	/**
	 * 根据用户角色id获取bitmap的key
	 * 
	 * @param roleId
	 * @return
	 */
	public static String getLoginBitmapRedisKey(Long roleId) {
		return BITMAP_KEY_PERFIX + Objects.requireNonNull(roleId);
	}

	/**
	 * 获取学生运行操作键
	 * 
	 * @param classId 班级id
	 * @return
	 */
	public static String getStudentOperationRunKey(Long classId, Long schemeId) {
		return STUDENT_OPERATION_KEY_PERFIX + STUDENT_OPERATION_RUN_KEY_PERFIX + classId + ":" + schemeId;
	}

	/**
	 * 获取学生调试操作键
	 * 
	 * @param classId 班级id
	 * @return
	 */
	public static String getStudentOperationDebugKey(Long classId, Long schemeId) {
		return STUDENT_OPERATION_KEY_PERFIX + STUDENT_OPERATION_DEBUG_KEY_PERFIX + classId + ":" + schemeId;
	}

	/**
	 * 获取学生编译操作键
	 * 
	 * @param classId 班级id
	 * @return
	 */
	public static String getStudentOperationCompileKey(Long classId, Long schemeId) {
		return STUDENT_OPERATION_KEY_PERFIX + STUDENT_OPERATION_COMPILE_KEY_PERFIX + classId + ":" + schemeId;
	}
}
