package com.anyview.utils;

import org.apache.commons.codec.digest.DigestUtils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 与系统相关的工具类
 * 需要注意的是, 每个微服务都会有一个{{@link #SCHEDULED_EXECUTOR}}对象, 会各自更新自己微服务上面对应的学期
 * 
 * @author pyc
 * @date 2020/11/19 11:28
 */
public abstract class AnyviewSystemUtil {

	/**
	 * 单线程的计划任务线程池
	 */
	private static final ScheduledExecutorService SCHEDULED_EXECUTOR = Executors.newSingleThreadScheduledExecutor();

	/**
	 * 缓存学期
	 */
	private static String term = getNewTerm();

	private static Date endTime = getEndCurrentTermTime();

	static {
		SCHEDULED_EXECUTOR.scheduleAtFixedRate(() -> {
			term = getNewTerm();
			endTime = getEndCurrentTermTime();
		}, 1, 1, TimeUnit.DAYS);
	}

	/**
	 * 获取当前学期 , 基于系统时间
	 * 
	 * @return
	 */
	public static String getThisTerm() {
		return term;
	}

	/**
	 * 获取这个学期的结束时间
	 *
	 * @return
	 */
	public static Date getEndTime() {
		return endTime;
	}

	/**
	 * 更新缓存学期的字符串
	 */
	private static synchronized String getNewTerm() {
		Calendar calendar = Calendar.getInstance();
		int thisYear = calendar.get(Calendar.YEAR);
		int thisMonth = calendar.get(Calendar.MONTH) + 1;

		// 1月份取去年
		// 2-7月是春季学期,其他月份是秋季学期
		return thisYear + (thisMonth == 1 ? -1 : 0) + (2 <= thisMonth && thisMonth <= 7 ? "春" : "秋");
	}

	public static String getStartCurrentTermTime() {
		String startTime;
		Calendar calendar = Calendar.getInstance();

		int curYear = calendar.get(Calendar.YEAR);
		int curMonth = calendar.get(Calendar.MONTH) + 1;
		if (2 <= curMonth && curMonth <= 7) {
			startTime = curYear + "-02-01 00:00:00";

		} else {
			startTime = (curMonth == 1 ? (curYear - 1) : curYear) + "-08-01 00:00:00";
		}

		return startTime;
	}

	public static Date getEndCurrentTermTime() {
		Calendar calendar = Calendar.getInstance();

		int curYear = calendar.get(Calendar.YEAR);
		int curMonth = calendar.get(Calendar.MONTH);

		if (Calendar.FEBRUARY <= curMonth && curMonth <= Calendar.JULY) {
			calendar.set(curYear, Calendar.AUGUST, 1, 12, 0, 0);

		} else {
			int endYear = curMonth >= Calendar.AUGUST ? curYear + 1 : curYear;
			calendar.set(endYear, Calendar.FEBRUARY, 1, 12, 0, 0);
		}

		return calendar.getTime();
	}

	/**
	 * 简单调用了DigestUtils的md5Hex方法
	 * 
	 * @param password
	 * @return
	 */
	public static String encodePassword(String password) {
		return DigestUtils.md5Hex(password);
	}

	/**
	 * 	使用SHA-256哈希算法对密码进行加密
	 */
	public static String hashPassword(String password) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(password.getBytes());

			// 将byte数组转换为Base64编码的字符串
			return Base64.getEncoder().encodeToString(hash);
		} catch (NoSuchAlgorithmException e) {
			e.printStackTrace();
			return null;
		}
	}
}
