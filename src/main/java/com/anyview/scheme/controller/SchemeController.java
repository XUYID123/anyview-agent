package com.anyview.scheme.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.CommonOperation;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.CatalogInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.service.*;
import com.anyview.scheme.utils.SchemeApplicationHelper;
import com.anyview.utils.SchemeXMLUtil;
import org.dom4j.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.stream.Collectors;

import static com.anyview.constants.ResultCodeEnum.QuestionRes;

/**
 * @author 哇卡哇卡
 */
@RestController
@RequestMapping("/scheme")
public class SchemeController {

	@Autowired
	private SchemeService schemeService;

	@Autowired
	private ClassService classService;

	@Autowired
	private SchoolService schoolService;

	@Autowired
	private CourseArrangeAndSchemeService courseArrangeAndSchemeService;

	@Autowired
	private CourseArrangeService courseArrangeService;

	@Autowired
	private QuestionService questionService;

	@Autowired
	private SchemeContentService schemeContentService;

	@Autowired
	private ExerciseService exerciseService;

	@Autowired
	private CatalogService catalogService;

	/**
	 * 列表查询
	 * @param pageNumber
	 * @param pageSize
	 * @param sortPropertyName
	 * @param sortRule
	 * @param schoolName
	 * @param collegeName
	 * @param courseName
	 * @param name
	 * @return
	 */
	@GetMapping("/list/teacher")
	public ResultDto<?> list(
			Integer pageNumber,
			Integer pageSize,
			String sortPropertyName,
			String sortRule,
			@RequestParam(required = false) String schoolName,
			@RequestParam(required = false) String collegeName,
			@RequestParam(required = false) String courseName,
			@RequestParam(required = false) String name,
			Long courseId
	) {
		Map<String, Object> params = new HashMap<>();
		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);
		// 搜索框参数
		params.put("schoolName", schoolName);
		params.put("collegeName", collegeName);
		params.put("courseName", courseName);
		params.put("name", name);
		params.put("courseId", courseId);
		// 获取当前用户信息
		UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
		params.put("roleId", userInfo.getRoleId());
		params.put("schoolId", userInfo.getSchoolId());
		params.put("userId", userInfo.getId());
		return ResultDto.buildSuccessData(schemeService.findByPage(pageNumber, pageSize, params));
	}

	/**
	 * 添加作业表
	 * @param request
	 * @param scheme
	 * @return
	 * @throws Exception
	 */
	@PostMapping(CommonOperation.OPERATE + "/teacher")
	public ResultDto<?> postInsert(
			HttpServletRequest request,
			Scheme scheme
	) throws Exception {
		// 获取当前用户信息
		UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();

		scheme.setCreatePersonId(userInfo.getId());
		scheme.setUpdatePersonId(userInfo.getId());
		scheme.setCreatePersonRoleId(userInfo.getRoleId());
		scheme.setUpdatePersonRoleId(userInfo.getRoleId());
		scheme.setType(0);

		scheme.setNewestInfo();
		return schemeService.insert(scheme) > 0 ? ResultDto.buildSuccessMessage("添加成功") : ResultDto.buildSimpleErrorMessage("添加失败");
	}


	/**
	 * 判断该角色是否有权限删除/修改该张作业表
	 * 由于传参问题使用postMapping
	 * @param schemeListJSON
	 * @return
	 */
	@PostMapping(CommonOperation.CHECK + "/teacher/isPermitted")
	public ResultDto<?> isPermitted(@RequestParam String schemeListJSON){
		List<Scheme>schemeList= JSON.parseArray(schemeListJSON,Scheme.class);
		// 获取当前用户信息
		UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();

		for (Scheme scheme : schemeList) {
			//查询该作业表所在学校的学校id
			Long schoolId=schoolService.findSchoolIdbyCourseId(Objects.requireNonNull(scheme.getCourseId()));
			//判断是否有权限修改该作业表
			// 不成立条件为：
			// 条件1：当前用户为校级管理员时
			// 		 不能处理超管的作业表,不能处理非本校的作业表，不能处理非自身创建的作业表
			//条件2： 当前用户为教师时
			//   	 非自身创建的作业表不能处理


			if((Objects.equals(userInfo.getRoleId(),1L) && (Objects.equals(scheme.getCreatePersonRoleId(),-1L)  || !Objects.equals(userInfo.getSchoolId(),schoolId) || !Objects.equals(scheme.getCreatePersonId(),userInfo.getId())))
					|| (Objects.equals(userInfo.getRoleId(),0L)  && !Objects.equals(userInfo.getRoleId(),scheme.getCreatePersonRoleId()) && !Objects.equals(userInfo.getId(),scheme.getCreatePersonId()))) {
				return ResultDto.buildSuccessResult(scheme.getName(),false);
			}
		}
		return ResultDto.buildSuccessData(true);
	}
	/**
	 * 修改作业表
	 * @param scheme
	 * @return
	 * @throws Exception
	 */
	@PutMapping(CommonOperation.OPERATE + "/teacher")
	public ResultDto<?> putUpdate(
			Scheme scheme
	) throws Exception {
		// 获取当前用户信息
		UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();

		scheme.setUpdatePersonId(userInfo.getId());
		scheme.setUpdatePersonRoleId(userInfo.getRoleId());

		scheme.setNewestInfo();
		return schemeService.update(scheme) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
	}

	/**
	 * 批量删除作业表
	 * @param schemeIds
	 * @return
	 */
	@DeleteMapping(CommonOperation.OPERATE + "/teacher")
	public ResultDto<?> delete(
			@RequestParam List<Long> schemeIds
	) {
		return schemeService.deleteAll(schemeIds) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildErrorMessage("删除失败", false);
	}

	/**
	 * 查询某张作业表详细信息
	 * @param id
	 * @return
	 */
	@GetMapping(CommonOperation.LIST + "/teacher/{id}")
	public ResultDto<?> get(@PathVariable Long id) {
		return ResultDto.buildSuccessData(schemeService.find(id));
	}
	/**
	 * 查询是否存在重名作业表
	 * @param id
	 * @return
	 */
	@GetMapping(CommonOperation.CHECK + "/teacher")
	public ResultDto<?> check(
			Long id,
			@RequestParam String schemeName,
			@RequestParam Long schoolId

	) {
		//查询条件
		HashMap<String, Object> params = new HashMap<>();
		params.put("name",schemeName);
		params.put("schoolId",schoolId);

		//开始查询
		List<Scheme> schemeList=schemeService.findByParams(params);

		//如果id不为空，去掉自己
		schemeList.removeIf(e -> Objects.equals(e.getId(),id));

		// list的大小是否为0 , 大于0则表示已存在 , 否则 , 不存在
		return ResultDto.success()
				.data(schemeList.size() > 0)
				.build();
	}

	/**
	 * 学生端的作业表获取
	 * @return
	 */
	@GetMapping("/list/student")
	public ResultDto<?> getSchemes() {
		// 获取当前用户信息
		UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();

		// 判断用户权限
		if (!userInfo.isStudent()) {
			throw new RuntimeException(userInfo + "不是学生");
		}

		return ResultDto.buildSuccessData(ResultCodeEnum.SchemeRes.getCode(), schemeService.listSchemesOfHomeWorkByStudentId(userInfo.getId()));
	}

	/**
	 * 单个作业表获取
	 * @param exerciseId 作业表id
	 * @return
	 * @throws DocumentException
	 */
	@GetMapping("/list/student/{exerciseId}")
	public ResultDto<JSONObject> getExercise(@PathVariable("exerciseId") Long exerciseId) throws DocumentException {
		JSONObject jsonObject = new JSONObject();

		Exercise exercise = exerciseService.find(exerciseId);

		// 如果没有删除
		if (exercise.getEnabled()) {
			Question question = questionService.find(exercise.getPid());

			jsonObject.put("questionFullName", "第" + question.getChapter() + "章-" + question.getName());
			jsonObject.put("doc", question.getSubject());

			// 如果该学生做过了这道题目 , 取学生做出来的答案 , 否则 , 取这道题目初始的答案模板
			jsonObject.put("stuCode", exercise.getAccumTime() != null && exercise.getAccumTime() != 0?
									  SchemeXMLUtil.exerciseContent(exercise.getContent()) :
									  question.getStuAnswer().replace("Allinclude.h", "allinclude.h")
			);
		}

		return ResultDto.buildSuccessData(QuestionRes.getCode(), jsonObject);

	}

	/**
	 * 获取某个作业表的具体信息
	 * @param exerciseId
	 * @return
	 */
	@GetMapping("/list/student/detail/{exerciseId}")
	public ResultDto<JSONObject> getAllInformationOfExercise(@PathVariable("exerciseId") Long exerciseId) {
		JSONObject jsonObject = new JSONObject();

		Map<String,Object> questionMap = new HashMap<>();
		Exercise exercise = exerciseService.find(exerciseId);

		// 如果没有删除
		if (exercise.getEnabled()) {
			Question question = questionService.find(exercise.getPid());

			//空则设成0
			if (exercise.getAccumTime() == null) {
				exercise.setAccumTime(0L);
			}
			question.setStuAnswer(question.getStuAnswer().replace("Allinclude.h", "allinclude.h"));
			questionMap.put("name",question.getName());
			questionMap.put("updateTime",question.getUpdatedDate());
			questionMap.put("remark",question.getRemark());
			questionMap.put("difficulty",question.getDifficulty());

			jsonObject.put("execise",exercise);
			jsonObject.put("question",questionMap);
		}

		return ResultDto.buildSuccessData(QuestionRes.getCode(), jsonObject);
	}
}

