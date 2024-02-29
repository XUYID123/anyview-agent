package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.CourseArrange;
import com.anyview.scheme.service.CourseArrangeService;
import com.anyview.scheme.service.UserFeignService;
import com.anyview.scheme.util.CodeVersionsUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author pyc
 * @date 2020/11/20 11:18
 */
@RestController
@RequestMapping("/course-arrange")
public class CourseArrangeController {

    @Resource
	private CourseArrangeService courseArrangeService;

    @Resource
	private UserFeignService userFeignService;

	@Resource
	private CodeVersionsUtil codeVersionsUtil;

	/**
	 * 分页列表查询
	 */
	@GetMapping(CommonOperation.LIST)
	public ResultDto<?> list(
			@RequestParam Integer pageNumber,
			@RequestParam Integer pageSize,
			String sortPropertyName,
			String sortRule,
			String schoolName,
			String collegeName,
			String majorName,
			String className,
			String courseName,
			String teacherName,
			@RequestParam(required = false, defaultValue = "true") Boolean showThisTerm
	) {
		Map<String, Object> params = new HashMap<>(9);

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("schoolName", schoolName);
		params.put("collegeName", collegeName);
		params.put("majorName", majorName);
		params.put("className", className);
		params.put("courseName", courseName);
		params.put("teacherName", teacherName);

		// 判断是否显示当前学期的课程编排
		if (showThisTerm) {
			params.put("thisTerm", AnyviewSystemUtil.getThisTerm());
		}

		// 获取当前用户信息
		UserInfo currentUserInfo = SchemeApplicationHelper.getCurrentUserInfo();

		// 对非管理员角色进行展示限制
		if (currentUserInfo.isSchoolManager()) {
			// 如果是管理员 , 传入管理员的学校id
			params.put("schoolId", currentUserInfo.getSchoolId());
		} else if (currentUserInfo.isTeacher()) {
			params.put("teacherId", currentUserInfo.getId());
		}

		return ResultDto.buildSuccessData(courseArrangeService.findByPage(pageNumber, pageSize, params));
	}

	/**
	 * restful - delete , 删除
	 */
	@DeleteMapping(CommonOperation.OPERATE)
	public ResultDto<?> delete(@RequestParam Long[] ids) {
		return courseArrangeService.deleteAll(ids) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildSimpleErrorMessage("删除失败");
	}

	/**
	 * 插入和更新都在这里执行
	 * @param courseArrangeId 如果是修改 , 那么courseArrangeId就是非null
	 */
	@RequestMapping(value = CommonOperation.OPERATE, method = { RequestMethod.POST, RequestMethod.PUT })
	public ResultDto<?> update(
			Long courseArrangeId,
			@RequestParam List<Long> classIds,
			@RequestParam Long courseId,
			@RequestParam Long teacherId,
			@RequestParam List<Long> schemeIds,
			@RequestParam String term,
			@RequestParam Integer isSaveMultipleVersionCode
	) {
		// 构造课程编排实体的List(每一个代表数据库中一行)
		List<CourseArrange> courseArrangeList = classIds.stream().map(classId -> {
			CourseArrange courseArrange = new CourseArrange();

			courseArrange.setClassId(classId);
			courseArrange.setTeacherId(teacherId);
			courseArrange.setCourseId(courseId);
			courseArrange.setTerm(term);
			courseArrange.setIsSaveMultipleVersionCode(isSaveMultipleVersionCode);

			// 设置创建/更新相关的基本属性
			courseArrange.setNewestInfo();

			return courseArrange;
		}).collect(Collectors.toList());

		// 给任一个课程编排设置要修改的id
		courseArrangeList.stream()
						 .findFirst()
						 .ifPresent(courseArrange -> courseArrange.setId(courseArrangeId));

		// 执行插入业务
		courseArrangeService.insert(courseArrangeList, new HashSet<>(schemeIds));

		// 事务已经提交 , user那边必然能够获取数据 , 此时再进行做题数据初始化(对涉及的所有班级进行)
		classIds.forEach(e -> {
			userFeignService.reloadClassExercise(e);
			userFeignService.reloadClassScoreTable(e);
		});

		return ResultDto.buildSuccessResult();
	}

	/**
	 * 获取指定课程编排的详细信息
	 */
	@GetMapping(CommonOperation.LIST + "/{id}")
	public ResultDto<?> getDateById(@PathVariable Long id) {
		return ResultDto.buildSuccessData(courseArrangeService.getDataById(id));
	}

	/**
	 * 根据个人导出学生多版本代码
	 */
	@GetMapping("/download/person/{courseArrangeId}")
	public void getPersonMultipleVersionCode(@PathVariable Long courseArrangeId,
											   HttpServletResponse response) throws IOException {
		// 判断是否能导出
		CourseArrange courseArrange = courseArrangeService.find(courseArrangeId);
		if (courseArrange.getIsSaveMultipleVersionCode() != 1) {
			throw new RuntimeException("该课程编排未开启保存多版本代码，无法导出");
		}
		// 导出前准备
		codeVersionsUtil.downloadPersonCodePrepared(response);
		// 导出逻辑
		courseArrangeService.getPersonCodeExcelByCourseArrangeId(response.getOutputStream(), courseArrangeId);
	}

	/**
	 * 根据题目导出学生多版本代码
	 */
	@GetMapping("/download/question/{courseArrangeId}")
	public void getQuestionMultipleVersionCode(@PathVariable Long courseArrangeId,
									   HttpServletResponse response) throws IOException {
		// 判断是否能导出
		CourseArrange courseArrange = courseArrangeService.find(courseArrangeId);
		if (courseArrange.getIsSaveMultipleVersionCode() != 1) {
			throw new RuntimeException("该课程编排未开启保存多版本代码，无法导出");
		}
		// 导出前准备
		codeVersionsUtil.downloadQuestionCodePrepared(response);
		// 导出逻辑
		courseArrangeService.getQuestionCodeExcelByCourseArrangeId(response.getOutputStream(), courseArrangeId);
	}
}
