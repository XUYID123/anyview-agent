package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.School;
import com.anyview.user.service.SchoolService;
import com.anyview.user.service.SystemSchoolService;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
@RestController
@RequestMapping("/school")
public class SchoolController {

	@Autowired
	private SchoolService schoolService;

	@Autowired
	private SystemSchoolService systemSchoolService;

	/**
	 * 列表查询
	 * @param pageNumber
	 * @param pageSize
	 * @param sortPropertyName
	 * @param sortRule
	 * @param name
	 * @param code
	 * @return
	 */
	@GetMapping(CommonOperation.LIST)
	public ResultDto<?> list(
			Integer pageNumber,
			Integer pageSize,
			String sortPropertyName,
			String sortRule,
			String name,
			String code
	) {
		Map<String, Object> params = new HashMap<>(3);

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("name", name);
		params.put("code", code);

		//为了老师需要，学生登录页面查询学校时暂时将游客大学给过滤掉
		PageInfo<School> pageInfo = schoolService.findByPage(pageNumber, pageSize, params);
		if(pageNumber==null && pageSize==null)
			pageInfo.getList().removeIf(school -> "游客大学".equals(school.getName()));

		return ResultDto.buildSuccessData(pageInfo);
	}

	/**
	 * 注册选中的系统学校到学校表
	 * @param systemSchoolIds
	 * @return
	 */
	@PostMapping(CommonOperation.OPERATE)
	public ResultDto<?> postInsert(@RequestParam List<Long> systemSchoolIds) throws Exception {
		int insertedCount = 0;

		for (Long systemSchoolId : systemSchoolIds) {
			School school = new School();
			school.setNewestInfo();
			school.setName(systemSchoolService.find(systemSchoolId).getName());

			insertedCount += schoolService.insert(school);
		}

		return insertedCount > 0 ? ResultDto.buildSuccessMessage("成功注册" + insertedCount + "个学校") : ResultDto.buildSimpleErrorMessage("注册学校失败");
	}

	/**
	 * 删除已注册的学校
	 * @param ids
	 * @return
	 */
	@DeleteMapping(CommonOperation.OPERATE)
	public ResultDto<?> delete(@RequestParam Long[] ids) {
		return schoolService.deleteAll(ids) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildSimpleErrorMessage("删除失败");
	}

}

