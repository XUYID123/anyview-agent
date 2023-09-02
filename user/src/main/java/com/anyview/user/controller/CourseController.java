package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Course;
import com.anyview.user.service.CollegeService;
import com.anyview.user.service.CourseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
@RestController
@RequestMapping("/course")
@Slf4j
public class CourseController {

	@Autowired
	private CourseService courseService;

	@Autowired
	private CollegeService collegeService;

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
			String collegeName,
			String name,
			@RequestParam(required = false) List<Long> collegeIds,
			@RequestParam(required = false) List<Long> schoolIds
	) {
		Map<String, Object> params = new HashMap<>();

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("schoolName", schoolName);
		params.put("collegeName", collegeName);
		params.put("name", name);

		// 其他模块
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

		return ResultDto.buildSuccessData(courseService.findByPage(pageNumber, pageSize, params));
	}

	/**
	 * 规则:
	 * 一个学校不允许存在同名课程
	 * @param id       课程id, 添加的时候为0 , 修改的时候非0
	 * @param schoolId 学校id
	 * @param name     需要进行校验的课程名字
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
		List<Course> list = courseService.findList(params, false);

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
		return courseService.deleteAll(ids) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildSimpleErrorMessage("删除失败");
	}

	/**
	 * 获取指定id的课程的信息
	 * @param id
	 * @return
	 */
	@GetMapping(CommonOperation.LIST + "/{id}")
	public ResultDto<?> get(@PathVariable Long id) {
		return ResultDto.buildSuccessData(courseService.getDataById(id));
	}

	/**
	 * restful - put , 更新
	 * @param course
	 * @param systemCourseIds
	 * @return
	 */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto<?> putUpdate(
			Course course,
			@RequestParam Long[] systemCourseIds
	) throws Exception {
		course.setNewestInfo();
		Objects.requireNonNull(course.getId());
		return courseService.update(course, systemCourseIds);
	}

	/**
	 * restful - post , 新增
	 * @param course
	 * @param systemCourseIds
	 * @return
	 */
	@PostMapping(CommonOperation.OPERATE)
	public ResultDto<?> postInsert(
			Course course,
			@RequestParam Long[] systemCourseIds
	) throws Exception {
		course.setNewestInfo();
		log.info("courseId:{},sysCourseIds{}",course.getId(),systemCourseIds);
		return courseService.insert(course, systemCourseIds);
	}
}
