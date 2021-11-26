package com.anyview.user.utils;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.User;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Manager;
import com.anyview.entity.Student;
import com.anyview.entity.Teacher;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.provider.PropertyProvider;
import com.anyview.dto.AnyviewRole;
import lombok.SneakyThrows;
import org.apache.commons.lang.StringUtils;
import org.springframework.mail.javamail.MimeMessageHelper;

import javax.mail.MessagingException;
import java.util.*;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadLocalRandom;

import static com.anyview.user.global.constant.UserConstants.FORGET_PWD_CHECK_CODE;
import static com.anyview.user.global.constant.UserConstants.UPDATE_PWD_CHECK_CODE;

/**
 * user模块全局工具
 * @author pyc
 * @date 2020/11/16 11:58
 */
public abstract class ApplicationHelper {

	/** 计划任务线程池 , 可执行计划任务 , 也可执行普通任务 */
	public static final ScheduledThreadPoolExecutor SCHEDULED_THREAD_POOL = new ScheduledThreadPoolExecutor(16);

	/**
	 * 随机密码的长度
	 */
	private static final int RANDOM_PASSWORD_LENGTH = 6;

	/**
	 * 获取当前用户(从数据库查)
	 * @return
	 */
	public static User getCurrentUserEntity() {
		// 从数据库中获取当前线程的UserInfo对应的User实体对象
		return findUserEntiryByUserInfo(CurrentUserInfo.get());
	}

	/**
	 * 从数据库中获取
	 * @param userInfo
	 * @return
	 */
	private static User findUserEntiryByUserInfo(UserInfo userInfo) {
		return findByRoleIdAndId(userInfo.getRoleId(), userInfo.getId());
	}

	/**
	 * 根据roleId确定去哪张表找
	 * @param roleId 确定是哪张表
	 * @param id     哪张表的id
	 */
	private static User findByRoleIdAndId(
			Long roleId,
			Long id
	) {
		return findByRoleIdAndParams(roleId, Collections.singletonMap("id", id));
	}

	/**
	 * 根据roleId和params找User
	 * @param roleId 角色权限id
	 * @param params findByParams的参数
	 * @return
	 */
	public static User findByRoleIdAndParams(
			Long roleId,
			Map<String, Object> params
	) {
		AnyviewRole role = AnyviewRole.as(roleId);
		// 判断roleId , 确定要去哪张表查
		if (role.isManager()) {
			// 查管理员表
			return BeanProvider.managerService.find(params);
		} else if (role.isTeacher()) {
			// 查教师表
			return BeanProvider.teacherService.find(params);
		} else if (role.isStudent()) {
			// 查学生表
			return BeanProvider.studentService.find(params);
		}
		return null;
	}

	/**
	 * @param user
	 * @return
	 */
	public static long update(User user) {
		return user instanceof Manager ?
			   BeanProvider.managerService.update((Manager) user) :
			   user instanceof Teacher ?
			   BeanProvider.teacherService.update((Teacher) user) :
			   user instanceof Student ?
			   BeanProvider.studentService.update((Student) user) :
			   0L;
	}

	/**
	 * 目前仅服务于{@link #resetPassword(Long[], Long)}
	 * @param roleId
	 * @return
	 */
	private static String getDefaultPasswordByRoleId(Long roleId) {
		AnyviewRole role = AnyviewRole.as(roleId);
		return role.isManager() ?
			   PropertyProvider.managerDefaultPassword :
			   role.isTeacher() ?
			   PropertyProvider.teacherDefaultPassword :
			   role.isStudent() ?
			   PropertyProvider.studentDefaultPassword :
			   null;
	}

	/**
	 * 生成[min,max]的整数
	 * @param min
	 * @param max
	 * @return
	 */
	private static int getRandomInt(
			int min,
			int max
	) {
		return ThreadLocalRandom.current().nextInt(max - min + 1) + min;
	}

	/**
	 * 构造length位随机密码
	 * @param length 随机密码的长度
	 * @return
	 */
	public static String getRandomPassword(final int length) {
		if(length < 3){
			throw new IllegalArgumentException("length必须不小于3");
		}

		// 0: 字母 , 1: 数字 , 2: 符号
		int[] lengthArray = new int[3];

		// 生成的范围是[1, length - 2] , 也就是至少剩2个空位给另外2个
		lengthArray[0] = getRandomInt(1, length - 2);

		// 剩余 length - lengthArray[0] 个空位 , 至少留1个空位给最后一个
		lengthArray[1] = getRandomInt(1, length - lengthArray[0] - 1);

		// 剩余 length - lengthArray[0] - lengthArray[1] 个空位 , 直接使用
		lengthArray[2] = length - lengthArray[0] - lengthArray[1];

		return RandomPasswordBuilder.builder(length)
									.randomLetter(lengthArray[0])
									.randomNumber(lengthArray[1])
									.randomSymbol(lengthArray[2])
									.build();
	}

	/**
	 * 是否为邮箱格式的字符串
	 * @param str
	 * @return
	 */
	private static boolean isEmail(String str) {
		return str.matches("[a-zA-Z0-9_]+@[0-9a-z]+(\\.[a-z]+)+");
	}

	/**
	 * 初始化学生密码
	 * @param studentId
	 * @param useDefaultPassword
	 * @return
	 * @throws Exception
	 */
	@SuppressWarnings("all")
	public static ResultDto<?> resetStudentPassword(
			Long studentId,
			boolean useDefaultPassword
	) throws Exception {
		return resetPassword(studentId, EnumConstants.authorityEnum.student.getValue(), useDefaultPassword);
	}

	/**
	 * 初始化教师的密码
	 * @param teacherId
	 * @param useDefaultPassword
	 * @return
	 */
	public static ResultDto<?> resetTeacherPassword(
			Long teacherId,
			boolean useDefaultPassword
	) throws Exception {
		return resetPassword(teacherId, EnumConstants.authorityEnum.teacher.getValue(), useDefaultPassword);
	}

	/**
	 * 初始化教师的密码
	 * @param managerId
	 * @param useDefaultPassword
	 * @return
	 */
	public static ResultDto<?> resetManagerPassword(
			Long managerId,
			boolean useDefaultPassword
	) throws Exception {
		return resetPassword(managerId, EnumConstants.authorityEnum.schoolManager.getValue(), useDefaultPassword);
	}

	/**
	 * 单个初始化密码
	 * @param id
	 * @param roleId
	 * @return
	 * @throws Exception
	 */
	public static ResultDto<?> resetPassword(
			Long id,
			Long roleId
	) throws Exception {
		return resetPassword(id , roleId, true);
	}

	/**
	 * 批量初始化密码
	 * @param ids
	 * @param roleId
	 * @return
	 * @throws Exception
	 */
	public static ResultDto<?> resetPassword(
			Long[] ids,
			Long roleId
	) throws Exception {
		return resetPassword(ids, roleId, true);
	}

	/**
	 * 单个初始化密码
	 * @param id
	 * @param roleId
	 * @param useDefaultPassword
	 * @return
	 * @throws Exception
	 */
	public static ResultDto<?> resetPassword(
			Long id,
			Long roleId,
			boolean useDefaultPassword
	) throws Exception {
		return resetPassword(new Long[]{ id }, roleId, useDefaultPassword);
	}

	/**
	 * 批量初始化密码(主要是为了统一邮件格式)
	 * @param ids
	 * @param roleId
	 * @param useDefaultPassword
	 * @return
	 * @throws Exception
	 */
	public static ResultDto<?> resetPassword(
			Long[] ids,
			Long roleId,
			boolean useDefaultPassword
	) throws Exception {
		// 复用
		MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(BeanProvider.javaMailSender.createMimeMessage());
		mimeMessageHelper.setFrom(Objects.requireNonNull(BeanProvider.javaMailSender.getUsername()));

		// 获取默认密码
		String newPassword = useDefaultPassword ? getDefaultPasswordByRoleId(roleId) : getRandomPassword(RANDOM_PASSWORD_LENGTH);

		// 邮箱List(用于记录发给了哪些人的邮箱)
		List<String> emailList = new ArrayList<>();

		// 遍历
		for (Long id : ids) {
			if(id == null){
				continue;
			}
			// 获取这个用户的信息
			User user = findByRoleIdAndId(roleId, id);

			// 1.先在数据库进行初始化
			user.setPasswordByEncryption(newPassword);
			update(user);

			// 2.设置邮件内容以及目的地
			mimeMessageHelper.setSubject(user.getName() + "的Anyview的账号密码");
			mimeMessageHelper.setText("你好，你在Anyview System的密码已经初始化成功，新密码为" + newPassword);

			// 3.判断邮箱格式合法性
			if (isEmail(user.getEmail())) {
				// 4.发送邮件通知
				mimeMessageHelper.setTo(user.getEmail());

				BeanProvider.javaMailSender.send(mimeMessageHelper.getMimeMessage());

				emailList.add(user.getEmail());
			}
		}

		// 使用建造者模式 , 随机密码的话 , 就不放在data里面
		return ResultDto.success()
						.message("初始化密码成功，已发送邮件至: " + StringUtils.join(emailList, "、"))
						.data(useDefaultPassword ? newPassword : null)
						.build();
	}

	public static void sendAuthCode(String email) throws MessagingException {
		MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(BeanProvider.javaMailSender.createMimeMessage());
		mimeMessageHelper.setFrom(BeanProvider.javaMailSender.getUsername());

		if (isEmail(email)){
			SCHEDULED_THREAD_POOL.execute(new Runnable() {
				@SneakyThrows
				@Override
				public void run() {
					mimeMessageHelper.setTo(email);
					mimeMessageHelper.setSubject("Anyview System");
					/**这里直接使用随机密码生成器生成随机的六位数数字验证码*/
					String authCode = new RandomPasswordBuilder(6).randomNumber(6).sb.toString();
					mimeMessageHelper.setText("验证码："+authCode+"，可用于注册，5分钟内有效，请勿泄露验证码！");
					BeanProvider.javaMailSender.send(mimeMessageHelper.getMimeMessage());
					/**将验证码存入redis*/
					RedisStrongUtil.set(email,authCode,300L);
				}
			});
		}
	}

	/**
	 * 向忘记密码的用户发送邮箱验证码发送邮箱验证码
	 * @param email 邮箱
	 * @throws MessagingException 邮箱服务异常
	 */
	public static void sendForUpdateAuthPwd(String email) throws MessagingException {
		MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(BeanProvider.javaMailSender.createMimeMessage());
		mimeMessageHelper.setFrom(Objects.requireNonNull(BeanProvider.javaMailSender.getUsername()));

		if (isEmail(email)){
			SCHEDULED_THREAD_POOL.execute(new Runnable() {
				@SneakyThrows
				@Override
				public void run() {
					mimeMessageHelper.setTo(email);
					mimeMessageHelper.setSubject("Anyview System");
					// 这里直接使用随机密码生成器生成随机的六位数数字验证码
					String authCode = new RandomPasswordBuilder(6).randomNumber(6).sb.toString();
					mimeMessageHelper.setText("验证码："+authCode+" ，用于修改密码，5分钟内有效，请勿泄露验证码！");
					BeanProvider.javaMailSender.send(mimeMessageHelper.getMimeMessage());
					// 将验证码存入redis，键为 邮箱 + UPDATE_PWD_CHECK_CODE
					RedisStrongUtil.set(email + UPDATE_PWD_CHECK_CODE,authCode,300L);
				}
			});
		}
	}

	/**
	 * 向修改的用户发送邮箱验证码发送邮箱验证码
	 * @param email 邮箱
	 * @throws MessagingException 邮箱服务异常
	 */
	public static void sendForForgetAuthPwd(String email) throws MessagingException {
		MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(BeanProvider.javaMailSender.createMimeMessage());
		mimeMessageHelper.setFrom(Objects.requireNonNull(BeanProvider.javaMailSender.getUsername()));

		if (isEmail(email)){
			SCHEDULED_THREAD_POOL.execute(new Runnable() {
				@SneakyThrows
				@Override
				public void run() {
					mimeMessageHelper.setTo(email);
					mimeMessageHelper.setSubject("Anyview System");
					// 这里直接使用随机密码生成器生成随机的六位数数字验证码
					String authCode = new RandomPasswordBuilder(6).randomNumber(6).sb.toString();
					mimeMessageHelper.setText("验证码："+authCode+" ，用于忘记密码，5分钟内有效，请勿泄露验证码！");
					BeanProvider.javaMailSender.send(mimeMessageHelper.getMimeMessage());
					// 将验证码存入redis，键为 邮箱 + UPDATE_PWD_CHECK_CODE
					RedisStrongUtil.set(email + FORGET_PWD_CHECK_CODE,authCode,300L);
				}
			});
		}
	}

	/**
	 * 随机密码生成器 , 用于生成随机密码(使用建造者模式)
	 * @author pyc
	 * @update 2021/4/2 强迫症犯了
	 */
	private static class RandomPasswordBuilder {

		private static final String LETTER = "qwertyuiopasdfghjklzxcvbnmQWERTYUIOPASDFGHJKLZXCVBNM";

		private static final int LETTER_LENGTH = LETTER.length();

		private static final String NUMBER = "0123456789";

		private static final int NUMBER_LENGTH = NUMBER.length();

		private static final String SYMBOL = "+-*/!@#$%&_=";

		private  static final int SYMBOL_LENGTH = SYMBOL.length();

		private final StringBuilder sb;

		private final ThreadLocalRandom random;

		/**
		 * 构造器
		 * @param length
		 */
		public RandomPasswordBuilder(int length) {
			sb = new StringBuilder(length);
			random = ThreadLocalRandom.current();
		}

		/**
		 * 建造者模式
		 * @param length
		 * @return
		 */
		public static RandomPasswordBuilder builder(int length) {
			return new RandomPasswordBuilder(length);
		}

		/**
		 * 获取随机字母字符串
		 * @param length 最终返回的字符串的长度
		 * @return
		 */
		public RandomPasswordBuilder randomLetter(int length) {
			for (int i = 0; i < length; i++) {
				sb.append(LETTER.charAt(random.nextInt(LETTER_LENGTH)));
			}
			return this;
		}

		/**
		 * 获取随机数字字符串
		 * @param length 最终返回的字符串的长度
		 * @return
		 */
		public RandomPasswordBuilder randomNumber(int length) {
			for (int i = 0; i < length; i++) {
				sb.append(NUMBER.charAt(random.nextInt(NUMBER_LENGTH)));
			}
			return this;
		}

		/**
		 * 获取随机符号字符串
		 * @param length 最终返回的字符串的长度
		 * @return
		 */
		public RandomPasswordBuilder randomSymbol(int length) {
			for (int i = 0; i < length; i++) {
				sb.append(SYMBOL.charAt(random.nextInt(SYMBOL_LENGTH)));
			}
			return this;
		}

		/**
		 * 最终创建
		 * @return
		 */
		public String build() {
			return this.sb.toString();
		}
	}
}
