package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.User;
import com.anyview.user.global.constant.UserConstants;
import com.anyview.user.service.UserService;
import com.anyview.user.utils.AnyviewSecurityUtil;
import com.anyview.user.utils.ApplicationHelper;
import com.anyview.user.utils.RedisStrongUtil;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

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
	 * @return 统一返回结果
	 */
	@PutMapping("/password")
	public ResultDto<?> editPassword(
			@RequestParam String oldPassword,
			@RequestParam String newPassword,
			@RequestParam String checkCode
	) throws Exception {
		if(checkCode == null){
			return ResultDto.buildSimpleErrorMessage("请输入验证码");
		}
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
	 * @param roleId 角色id
	 * @param schoolId 学校id
	 * @param username 用户名
	 * @param email 邮箱
	 * @return 统一返回结果
	 * @throws Exception 异常
	 */
	@RequestMapping("/forgot")
	public ResultDto<?> forgotPassword(
			@RequestParam Long roleId,
			@RequestParam Long schoolId,
			@RequestParam String username,
			@RequestParam String email
	) throws Exception {
		Map<String, Object> params = new HashMap<>(8);
		params.put("roleId", roleId);
		params.put("schoolId", schoolId);
		params.put("username", username);
		// 判断roleId , 确定要去哪张表查 , 获取User对象
		User user = ApplicationHelper.findByRoleIdAndParams(roleId, params);
		// 校验用户和邮箱
		ResultDto<?> checkResult = checkUserAndEmail(user,email);
		if(checkResult.isErrorResult()){
			return checkResult;
		}
		// 重置密码
		ApplicationHelper.resetPassword(Objects.requireNonNull(user).getId(),user.getRoleId(),false);
		return ResultDto.buildSuccessData("重置密码成功!");
	}

	/**
	 * 修改个人信息
	 * @param email 邮箱
	 * @return 统一返回结果
	 */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto<?> update(String email,String checkCode) {
		if(checkCode == null){
			return ResultDto.buildSimpleErrorMessage("请输入验证码");
		}
		// 从数据库中获取当前请求的用户对象
		User currentUser = ApplicationHelper.getCurrentUserEntity();
		if(currentUser == null){
			return ResultDto.buildSimpleErrorMessage("请先登陆！");
		}
		//如果验证码错误
		if(!checkCode.equals(RedisStrongUtil.get(UserConstants.AUTH_CODE +email))){
			return ResultDto.buildSimpleErrorMessage("验证码错误！");
		}


		// 设置最新的个人信息
		currentUser.setEmail(email);

		// 更新用户的个人信息
		return ApplicationHelper.update(currentUser) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
	}


	/**
	 * 校验用户和邮箱
	 * @param user 用户信息
	 * @param email 邮箱
	 * @return 统一返回结果
	 */
	private static ResultDto<?> checkUserAndEmail(User user,String email){
		if(user == null){
			return ResultDto.buildSimpleErrorMessage("在此大学中无此账号");
		}
		// 未绑定邮箱 返回
		if(user.getEmail() == null || "".equals(user.getEmail())){
			return ResultDto.buildSimpleErrorMessage("用户未绑定邮箱，无法重置密码");
		}
		// 输入邮箱非用户绑定邮箱 返回
		if(!email.equals(user.getEmail())){
			return ResultDto.buildSimpleErrorMessage("输入邮箱非用户绑定邮箱");
		}
		return ResultDto.buildSuccessResult();
	}
}
