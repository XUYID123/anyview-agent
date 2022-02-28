package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ClassEntity;
import com.anyview.user.service.ClassService;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
@RestController
@RequestMapping("/class")
public class ClassController {

	@Autowired
	private ClassService classService;

	/**
	 * 列表查询
	 * @param pageNumber
	 * @param pageSize
	 * @param sortPropertyName
	 * @param sortRule
	 * @param schoolName
	 * @param collegeName
	 * @param majorName
	 * @param name
	 * @param year
	 * @param majorIds
	 * @param showThisTerm
	 * @return
	 */
	@PostMapping(CommonOperation.LIST)
	public ResultDto<?> list(
			Integer pageNumber,
			Integer pageSize,
			String sortPropertyName,
			String sortRule,
			String schoolName,
			String collegeName,
			String majorName,
			@RequestParam(value = "className", required = false) String name,
			Integer year,
			@RequestParam(value = "majorIds[]", required = false) List<Long> majorIds,
			Boolean showThisTerm
	) {
		Map<String, Object> params = new HashMap<>();

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("schoolName", schoolName);
		params.put("collegeName", collegeName);
		params.put("majorName", majorName);
		params.put("name", name);
		params.put("year", year);

		// 获取当前用户信息
		UserInfo userInfo = CurrentUserInfo.get();

		// 如果是校级管理员 , 默认加入自己的学校id
		if (userInfo.isSchoolManager()) {
			params.put("schoolId", userInfo.getSchoolId());
		}else if(userInfo.isTeacher()){
			params.put("classIds", classService.findByTeacherId(userInfo.getId(), showThisTerm)
											   .stream()
											   .map(ClassEntity::getId)
											   .collect(Collectors.toList())
			);
		}

		// 通过专业id筛选
		params.put("majorIds", majorIds);

		PageInfo<ClassEntity> pageInfo = classService.findByPage(pageNumber, pageSize, params);
		pageInfo.setList(pageInfo.getList().stream().sorted((classEntity1,classEntity2)-> classEntity2.getYear()-classEntity1.getYear()).collect(Collectors.toList()));
		return ResultDto.buildSuccessData(pageInfo);
	}

	/**
	 * 规则:
	 * 一个学校不允许存在相同名字的班级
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
		List<ClassEntity> list = classService.findList(params, false);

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
		return classService.deleteAll(ids) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildErrorMessage("删除失败", false);
	}

	/**
	 * restful - get , 获取
	 * @param id
	 * @return
	 */
	@GetMapping(CommonOperation.LIST + "/{id}")
	public ResultDto<?> get(@PathVariable Long id) {
		return ResultDto.buildSuccessData(classService.getDataById(id));
	}

	/**
	 * restful - put , 更新
	 * @param classEntity
	 * @return
	 */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto<?> putUpdate(ClassEntity classEntity) throws Exception {
		classEntity.setNewestInfo();
		Objects.requireNonNull(classEntity.getId());
		return classService.update(classEntity) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
	}

	/**
	 * restful - post , 新增
	 * @param classEntity
	 * @return
	 */
	@PostMapping(CommonOperation.OPERATE)
	public ResultDto<?> postInsert(ClassEntity classEntity) throws Exception {
		classEntity.setNewestInfo();
		return classService.insert(classEntity) > 0 ? ResultDto.buildSuccessMessage("添加成功") : ResultDto.buildSimpleErrorMessage("添加失败");
	}

}
