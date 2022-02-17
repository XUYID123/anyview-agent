package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Teacher;
import com.anyview.user.service.TeacherService;
import com.anyview.dto.CurrentUserInfo;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
@RestController
@RequestMapping("/teacher")
public class TeacherController {

	@Autowired
	private TeacherService teacherService;

	@GetMapping("/currentTeacher")
	public ResultDto<?> getCurrentTeacher(){
		return teacherService.getCurrentTeacherDetailInfo();
	}

	/**
	 * 分页列表查询
	 * @param pageNumber
	 * @param pageSize
	 * @param sortPropertyName
	 * @param sortRule
	 * @param schoolName
	 * @param collegeName
	 * @param username
	 * @param name
	 * @param collegeIds
	 * @param schoolIds
	 * @return
	 */
	@GetMapping(CommonOperation.LIST)
	public ResultDto<PageInfo<Teacher>> list(
			Integer pageNumber,
			Integer pageSize,
			String sortPropertyName,
			String sortRule,
			String schoolName,
			String collegeName,
			String username,
			String name,
			@RequestParam(required = false) List<Long> collegeIds,
			@RequestParam(required = false) List<Long> schoolIds
	) {
		Map<String, Object> params = new HashMap<>(6);

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("schoolName", schoolName);
		params.put("collegeName", collegeName);
		params.put("username", username);
		params.put("name", name);

		// 筛选
		params.put("collegeIds", collegeIds);

		// 获取当前用户信息
		UserInfo userInfo = CurrentUserInfo.get();

		// 如果是校级管理员 , 默认加入自己的学校id
		if (userInfo.isSchoolManager()) {
			if (schoolIds == null) {
				schoolIds = Collections.singletonList(userInfo.getSchoolId());
			} else {
				schoolIds.add(userInfo.getSchoolId());
			}
		}

		params.put("schoolIds", schoolIds);

		return ResultDto.buildSuccessData(teacherService.findByPage(pageNumber, pageSize, params));
	}


	/**
	 * 检查这个学校是否已存在相同用户名的教师
	 * @param id
	 * @param schoolId
	 * @param username
	 * @return
	 */
	@GetMapping(CommonOperation.CHECK)
	public ResultDto<?> check(
			Long id,
			@RequestParam Long schoolId,
			@RequestParam String username
	) {
		// 查询条件
		HashMap<String, Object> params = new HashMap<>();
		params.put("username", username);
		params.put("schoolId", schoolId);

		// 查询相同用户名的教师
		List<Teacher> list = teacherService.findList(params, false);

		// 移除自己
		list.removeIf(e -> Objects.equals(e.getId(), id));

		// list的大小是否为0 , 大于0则表示已存在 , 否则 , 不存在
		return ResultDto.success()
						.data(list.size() > 0)
						.build();
	}

	/**
	 * 批量初始化密码
	 * @param ids
	 * @return
	 * @throws Exception
	 */
	@PutMapping(CommonOperation.INITIALIZE)
	public ResultDto<?> initialize(@RequestParam Long[] ids) throws Exception {
		return teacherService.resetPassword(ids);
	}

	/**
	 * restful - post , 添加
	 * @param teacher
	 * @return
	 */
	@PostMapping(CommonOperation.OPERATE)
	public ResultDto<?> postInsert(Teacher teacher) throws Exception {
		teacher.setNewestInfo();
		return teacherService.insert(teacher, false);
	}

	/**
	 * restful - put , 修改
	 * @param teacher
	 * @return
	 */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto<?> putUpdate(Teacher teacher) throws Exception {
		teacher.setNewestInfo();
		Objects.requireNonNull(teacher.getId());
		return teacherService.update(teacher) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
	}


	/**
	 * restful - delete , 删除
	 * @param ids
	 * @return
	 */
	@DeleteMapping(CommonOperation.OPERATE)
	public ResultDto<?> delete(@RequestParam Long[] ids) {
		return teacherService.deleteAll(ids) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildSimpleErrorMessage("删除失败");
	}

	/**
	 * restful - get , 获取
	 * @param id
	 * @return
	 */
	@GetMapping(CommonOperation.LIST + "/{id}")
	public ResultDto<?> get(@PathVariable Long id) {
		return ResultDto.buildSuccessData(teacherService.getDataById(id));
	}

}
