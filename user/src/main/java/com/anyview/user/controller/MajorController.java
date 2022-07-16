package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Major;
import com.anyview.user.service.MajorService;
import com.anyview.dto.CurrentUserInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
@RestController
@RequestMapping("/major")
public class MajorController {

	@Autowired
	private MajorService majorService;

	/**
	 * 分页列表查询
	 * @param pageNumber
	 * @param pageSize
	 * @param sortPropertyName
	 * @param sortRule
	 * @param schoolName
	 * @param collegeName
	 * @param name
	 * @param collegeIds
	 * @return
	 */
	@GetMapping(CommonOperation.LIST)
	public ResultDto<?> list(
			Integer pageNumber,
			Integer pageSize,
			String sortPropertyName,
			String sortRule,
			String schoolName,
			String collegeName,
			String name,
			@RequestParam(required = false) List<Long> collegeIds
	) {
		Map<String, Object> params = new HashMap<>();

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("schoolName", schoolName);
		params.put("collegeName", collegeName);
		params.put("name", name);

		// 通过学院id筛选
		params.put("collegeIds", collegeIds);

		// 获取当前用户信息
		UserInfo userInfo = CurrentUserInfo.get();

		// 如果是校级管理员 , 默认加入自己的学校id
		if (userInfo.isSchoolManager()) {
			params.put("schoolId", userInfo.getSchoolId());
		}

		return ResultDto.buildSuccessData(majorService.findByPage(pageNumber, pageSize, params));
	}

	/**
	 * 规则:
	 * 一个学校内不允许存在重名专业
	 * @param id
	 * @param schoolId
	 * @param name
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

		// 查询这个
		List<Major> list = majorService.findList(params, false);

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
		return majorService.deleteAll(ids) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildSimpleErrorMessage("删除失败");
	}

	/**
	 * restful - get , 获取
	 * @param id
	 * @return
	 */
	@GetMapping(CommonOperation.LIST + "/{id}")
	public ResultDto<?> get(@PathVariable Long id) {
		return ResultDto.buildSuccessData(majorService.getDataById(id));
	}

	/**
	 * restful - put , 更新
	 * @param major
	 * @return
	 */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto<?> putUpdate(Major major) throws Exception {
		major.setNewestInfo();
		Objects.requireNonNull(major.getId());
		return majorService.update(major) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
	}

	/**
	 * restful - post , 添加
	 * @param major
	 * @return
	 */
	@PostMapping(CommonOperation.OPERATE)
	public ResultDto<?> postInsert(Major major) throws Exception {
		major.setNewestInfo();
		return majorService.insert(major) > 0 ? ResultDto.buildSuccessMessage("添加成功") : ResultDto.buildSimpleErrorMessage("添加失败");
	}

}
