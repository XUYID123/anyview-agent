package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.User;
import com.anyview.user.service.UserService;
import com.anyview.user.utils.AnyviewSecurityUtil;
import com.anyview.user.utils.ApplicationHelper;
import com.anyview.user.utils.RedisStrongUtil;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

import static com.anyview.user.global.constant.UserConstants.FORGET_PWD_CHECK_CODE;
import static com.anyview.user.global.constant.UserConstants.UPDATE_PWD_CHECK_CODE;

/**
 * 个人信息相关的Controller
 * @author pyc
 * @date 2020/11/16 23:18
 */
@RestController
@RequestMapping("personal")
public class PersonalController {

	@Resource
	UserService userService;

	/**
	 * 个人信息 - 修改密码
	 * @param oldPassword 旧密码
	 * @param newPassword 新密码
	 * @return
	 */
	@PutMapping("/password")
	public ResultDto<?> editPassword(
			@RequestParam String oldPassword,
			@RequestParam String newPassword,
			@RequestParam String checkCode
	) throws Exception {
		// 从数据库中获取当前请求的用户对象
		User currentUser = ApplicationHelper.getCurrentUserEntity();
		if(currentUser == null){
			return ResultDto.buildSimpleErrorMessage("请先登陆！");
		}
		// 判断用户验证邮箱是否绑定
		String userEmail = userService.getEmailIfAbsent(currentUser);
		if(userEmail == null || "".equals(userEmail)){
			return ResultDto.buildSimpleErrorMessage("用户未绑定邮箱!");
		}
		//如果验证码错误
		if(!checkCode.equals(RedisStrongUtil.get(currentUser.getEmail() + UPDATE_PWD_CHECK_CODE))){
			return ResultDto.buildSimpleErrorMessage("验证码错误！");
		}
		// 解密
		oldPassword = AnyviewSecurityUtil.decrypt(oldPassword);
		newPassword = AnyviewSecurityUtil.decrypt(newPassword);

		// 旧密码对上了
		if (currentUser.compareInputPassword(oldPassword)) {
			// 为当前用户设置新密码
			currentUser.setPasswordByEncryption(newPassword);

			// 保存到数据库
			ApplicationHelper.update(currentUser);

			return ResultDto.buildSuccessMessage("修改密码成功");
		}
		return ResultDto.buildSimpleErrorMessage("您输入的旧密码有误");
	}

	/**
	 * 个人信息 - 忘记密码
	 * @param checkCode 验证码
	 */
	@RequestMapping("/forgot")
	public ResultDto<?> forgotPassword(
			@RequestParam String checkCode
	) throws Exception {
		User currentUser = ApplicationHelper.getCurrentUserEntity();
		String userEmail = userService.getEmailIfAbsent(currentUser);
		// 未绑定邮箱 返回
		if(userEmail == null || "".equals(userEmail)){
			return ResultDto.buildSimpleErrorMessage("用户未绑定邮箱");
		}
		// 验证码错误 返回
		if(!checkCode.equals(RedisStrongUtil.get(currentUser.getEmail() + FORGET_PWD_CHECK_CODE))){
			return ResultDto.buildSimpleErrorMessage("验证码错误！");
		}
		// 重置密码
		ApplicationHelper.resetPassword(currentUser.getId(),currentUser.getRoleId());
		return ResultDto.buildSuccessData("重置密码成功!");
	}

	/**
	 * 修改个人信息
	 * @param email
	 * @return
	 */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto<?> update(String email) {
		// 获取用户实体
		User user = ApplicationHelper.getCurrentUserEntity();

		// 设置最新的个人信息
		user.setEmail(email);

		// 更新用户的个人信息
		return ApplicationHelper.update(user) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
	}

}
