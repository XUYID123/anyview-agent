package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.College;
import com.anyview.user.service.CollegeService;
import com.anyview.dto.CurrentUserInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * @author pyc
 * @date 2020/10/26 14:34
 */
@RestController
@RequestMapping("/college")
public class CollegeController {

	@Autowired
	private CollegeService collegeService;

	/**
	 * 列表查询
	 * @param pageNumber
	 * @param pageSize
	 * @param sortPropertyName
	 * @param sortRule
	 * @param schoolName
	 * @param name
	 * @param schoolIds
	 * @return
	 */
	@GetMapping(CommonOperation.LIST)
	public ResultDto<?> list(
			Integer pageNumber,
			Integer pageSize,
			String sortPropertyName,
			String sortRule,
			String schoolName,
			String name,
			@RequestParam(required = false) List<Long> schoolIds
	) {
		Map<String, Object> params = new HashMap<>();

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("schoolName", schoolName);
		params.put("name", name);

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

		return ResultDto.buildSuccessData(collegeService.findByPage(pageNumber, pageSize, params));
	}

	/**
	 * 规则:
	 * 一个学校不允许存在相同名字的学院
	 * @param id       班级id , 添加的时候为0 , 修改的时候非0
	 * @param schoolId 学校id
	 * @param name     需要进行校验的班级名字
	 * @return
	 */
	@GetMapping(CommonOperation.CHECK)
	public ResultDto<?> check(
			Long id,
			@RequestParam Long schoolId,
			@RequestParam String name
	) {
		// 查询条件
		HashMap<String, Object> params = new HashMap<>();
		params.put("name", name);
		params.put("schoolId", schoolId);

		// 查询这个学校里同名的班级
		List<College> list = collegeService.findList(params, false);

		// 移除自己
		list.removeIf(e -> Objects.equals(e.getId(), id));

		// list的大小是否为0 , 大于0则表示已存在 , 否则 , 不存在
		return ResultDto.success()
						.data(list.size() > 0)
						.build();
	}

	/**
	 * restful - delete , 删除
	 * @param ids
	 * @return
	 */
	@DeleteMapping(CommonOperation.OPERATE)
	public ResultDto<?> delete(@RequestParam Long[] ids) {
		return collegeService.deleteAll(ids) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildSimpleErrorMessage("删除失败");
	}

	/**
	 * restful - get , 获取
	 * @param id
	 * @return
	 */
	@GetMapping(CommonOperation.LIST + "/{id}")
	public ResultDto<?> get(@PathVariable Long id) {
		return ResultDto.buildSuccessData(collegeService.find(id));
	}

	/**
	 * restful - put , 更新
	 * @param college
	 * @return
	 */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto<?> putUpdate(College college) throws Exception {
		college.setNewestInfo();
		Objects.requireNonNull(college.getId());
		return collegeService.update(college) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
	}

	/**
	 * restful - post , 新增
	 * @param college
	 * @return
	 */
	@PostMapping(CommonOperation.OPERATE)
	public ResultDto<?> postInsert(College college) throws Exception {
		college.setNewestInfo();
		return collegeService.insert(college) > 0 ? ResultDto.buildSuccessMessage("添加成功") : ResultDto.buildSimpleErrorMessage("添加失败");
	}

}
