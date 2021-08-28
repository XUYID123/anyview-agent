package com.anyview.dto;

import com.anyview.entity.Manager;
import com.anyview.entity.Student;
import com.anyview.entity.Teacher;
import com.anyview.utils.AnyviewSystemUtil;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.Objects;

/**
 * {@link Manager},{@link Teacher},{@link Student}的基类
 * @author pyc
 */
@EqualsAndHashCode(callSuper = false)
@Data
@NoArgsConstructor
@AllArgsConstructor
public abstract class User extends UserInfo {


	/**
	 * 登录账号/用户名, 对老师来说是工号, 对学生来说是学号
	 */
	protected String username;

	/**
	 * 密码(加密后的)
	 */
	protected String password;

	/**
	 * 邮箱
	 */
	protected String email;

	/**
	 * 最后一次登录的ip
	 */
	protected String lastLoginIp;

	/**
	 * 最后一次登录的时间
	 */
	protected Date lastLoginDate;

	/**
	 * 是否锁定
	 */
	protected Boolean isLocked;

	/**
	 * 锁定日期
	 */
	protected Date lockedDate;

	/**
	 * 连续登录失败次数
	 */
	protected Integer loginFailureCount;

	/**
	 * 将数据库中的密码(加密过的)与用户输入的密码(未加密的密码)进行比较
	 * @param inputPassword 用户输入的密码
	 * @return
	 */
	public final boolean compareInputPassword(String inputPassword) {
		return Objects.equals(AnyviewSystemUtil.encodePassword(id + inputPassword), password);
	}

	/**
	 * 以加密的方式设置密码
	 * @param newPassword 未加密的新密码
	 */
	public final void setPasswordByEncryption(String newPassword) {
		setPassword(AnyviewSystemUtil.encodePassword(Objects.requireNonNull(id) + newPassword));
	}

	/**
	 * 为了能与jwt返回的issuedAt一致, 需要以整型方式除以1000之后再乘回来 , 具体原因在{@link io.jsonwebtoken.impl.JwtMap#setDate(String, Date)}
	 * @return
	 */
	public final Long getLastLoginTime() {
		return lastLoginDate != null ? lastLoginDate.getTime() / 1000 * 1000 : 0;
	}

	public User(String name,String username, String password, String email) {
		super(name);
		this.username = username;
		this.password = password;
		this.email = email;
	}
}
