package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Manager;
import com.anyview.user.service.ManagerService;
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
@RequestMapping("/manager")
public class ManagerController {

	@Autowired
	private ManagerService managerService;

	/**
	 * 分页列表查询
	 * @param pageNumber
	 * @param pageSize
	 * @param sortPropertyName
	 * @param sortRule
	 * @param schoolName
	 * @param username
	 * @param name
	 * @return
	 */
	@GetMapping(CommonOperation.LIST)
	public ResultDto<?> list(
			Integer pageNumber,
			Integer pageSize,
			String sortPropertyName,
			String sortRule,
			String schoolName,
			String username,
			String name
	) {
		Map<String, Object> params = new HashMap<>(5);

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("schoolName", schoolName);
		params.put("username", username);
		params.put("name", name);

		return ResultDto.buildSuccessData(managerService.findByPage(pageNumber, pageSize, params));
	}


	/**
	 * 规则:
	 * 一个学校内,不允许存在重复用户名的管理员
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

		// 查询这个
		List<Manager> list = managerService.findList(params, false);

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
		return managerService.deleteAll(ids) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildSimpleErrorMessage("删除失败");
	}

	/**
	 * restful - get , 获取
	 * @param id
	 * @return
	 */
	@GetMapping(CommonOperation.LIST + "/{id}")
	public ResultDto<?> get(@PathVariable Long id) {
		return ResultDto.buildSuccessData(managerService.find(id));
	}

	/**
	 * restful - put , 更新
	 * @param manager
	 * @return
	 */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto<?> putUpdate(Manager manager) throws Exception {
		manager.setNewestInfo();
		Objects.requireNonNull(manager.getId());
		return managerService.update(manager) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
	}


	/**
	 * restful - post , 添加
	 * @param manager
	 * @return
	 */
	@PostMapping(CommonOperation.OPERATE)
	public ResultDto<?> postInsert(Manager manager) throws Exception {
		manager.setNewestInfo();
		return managerService.insert(manager, false);
	}

	/**
	 * 批量初始化密码
	 * @param ids
	 * @return
	 * @throws Exception
	 */
	@PutMapping(CommonOperation.INITIALIZE)
	public ResultDto<?> initialize(@RequestParam Long[] ids) throws Exception {
		return managerService.resetPassword(ids);
	}

}
