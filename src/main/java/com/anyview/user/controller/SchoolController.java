package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.School;
import com.anyview.user.dto.SimpleSchool;
import com.anyview.user.service.SchoolService;
import com.anyview.user.service.SystemSchoolService;
import com.anyview.user.utils.RedisStrongUtil;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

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

	@Autowired
	private RedisTemplate<String, Object> redisTemplate;

	String schoolsRedisKey = "schools";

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

		return ResultDto.buildSuccessData(schoolService.findByPage(pageNumber, pageSize, params));
	}

	@GetMapping("listAll")
	public ResultDto<?> getLoginSchools() {
		Object schoolList = redisTemplate.opsForValue().get(schoolsRedisKey);
		if(schoolList != null) {
			//可能会出现极短时间的数据不一致的情况
			return ResultDto.buildSuccessData(schoolList);
		}
		List<School> allSchool = schoolService.findAll();
		List<Object> simpleSchools = new LinkedList<>();

		for (School school : allSchool) {
			//暂定过滤游客大学
			if (!"游客大学".equals(school.getName())) {
				simpleSchools.add(new SimpleSchool(school.getId(), school.getName()));
			}
		}
		//不用list存的原因是 避免出现并发问题（重复向集合内加入值）
		redisTemplate.opsForValue().setIfAbsent(schoolsRedisKey, simpleSchools);
		return ResultDto.buildSuccessData(simpleSchools);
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

		if (insertedCount > 0) {
			RedisStrongUtil.del(schoolsRedisKey);
			return ResultDto.buildSuccessMessage("成功注册" + insertedCount + "个学校");
		}
		return ResultDto.buildSimpleErrorMessage("注册学校失败");
	}

	/**
	 * 删除已注册的学校
	 * @param ids
	 * @return
	 */
	@DeleteMapping(CommonOperation.OPERATE)
	public ResultDto<?> delete(@RequestParam Long[] ids) {
		if(schoolService.deleteAll(ids) > 0) {
			RedisStrongUtil.del(schoolsRedisKey);
			return ResultDto.buildSuccessMessage("删除成功");
		}
		return ResultDto.buildSimpleErrorMessage("删除失败");
	}

}

