package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.SystemSchool;
import com.anyview.user.service.SystemSchoolService;
import com.anyview.user.utils.ExcelUtil;
import com.anyview.user.utils.FileUtil;
import com.anyview.user.provider.PropertyProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
@RequestMapping("/system-school")
public class SystemSchoolController {

	@Autowired
	private SystemSchoolService systemSchoolService;

	/**
	 * 列表查询
	 * @param pageNumber
	 * @param pageSize
	 * @param sortPropertyName
	 * @param sortRule
	 * @param name
	 * @param address
	 * @return
	 */
	@GetMapping(CommonOperation.LIST)
	public ResultDto<?> list(
			@RequestParam Integer pageNumber,
			@RequestParam Integer pageSize,
			String sortPropertyName,
			String sortRule,
			String name,
			String address
	) {
		Map<String, Object> params = new HashMap<>(4);

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("name", name);
		params.put("address", address);

		return ResultDto.buildSuccessData(systemSchoolService.findByPage(pageNumber, pageSize, params));
	}

	/**
	 * 批量导入系统学校（用excel文件）
	 * @param file
	 * @return
	 */
	@PostMapping(CommonOperation.IMPORT)
	public ResultDto<?> batchImport(MultipartFile file) {
		if (FileUtil.isExcelFile(Objects.requireNonNull(file))) {
			// excel文件的处理

			try {
				// 使用easypoi读取excel(也就是说实体类需要加上easypoi的注解)
				List<SystemSchool> systemSchoolList = ExcelUtil.readSystemSchoolExcelByEasypoi(file, 0, 1, SystemSchool.class);

				// 遍历保存
				// 使用on duplicate update语句进行插入(记得设置学校标识码为唯一索引)
				systemSchoolList.forEach(systemSchoolService::insert);

				return ResultDto.buildSuccessMessage("成功导入" + systemSchoolList.size() + "个学校");
			} catch (Exception e) {
				e.printStackTrace();
				return ResultDto.buildSimpleErrorMessage(e.getMessage());
			}

		} else {
			// 非excel文件的处理

			return ResultDto.buildSimpleErrorMessage("请上传xlsx或xls文件");
		}
	}

	/**
	 * 获取所有所在地选项
	 * @return
	 */
	@GetMapping("/address")
	public ResultDto<?> getAddress() {
		return ResultDto.buildSuccessData(
				systemSchoolService.findAll()
								   .stream()
								   .map(SystemSchool::getAddress)
								   .collect(Collectors.toSet())
		);
	}

	/**
	 * 下载模板文件
	 * @return
	 * @throws Exception
	 */
	@GetMapping(CommonOperation.TEMPLATE)
	public ResponseEntity<?> getTemplate() throws Exception {
		return FileUtil.getClassPathFileToResponseEntity(PropertyProvider.classpathOfSystemSchoolExcel);
	}
}
