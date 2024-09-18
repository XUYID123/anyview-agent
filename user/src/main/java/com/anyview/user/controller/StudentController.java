package com.anyview.user.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.AnyviewEntity;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.Student;
import com.anyview.user.provider.PropertyProvider;
import com.anyview.user.service.ClassService;
import com.anyview.user.service.StudentService;
import com.anyview.user.utils.ExcelUtil;
import com.anyview.user.utils.FileUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
@RestController
@RequestMapping("/student")
public class StudentController {

	@Autowired
	private StudentService studentService;

	@Autowired
	private ClassService classService;

	/**
	 * 查询学生列表
	 * @param pageNumber
	 * @param pageSize
	 * @param sortPropertyName
	 * @param sortRule
	 * @param schoolName
	 * @param collegeName
	 * @param majorName
	 * @param className
	 * @param username
	 * @param name
	 * @param showThisTerm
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
			String majorName,
			String className,
			String username,
			String name,
			Boolean showThisTerm
	) {
		Map<String, Object> params = new HashMap<>(8);

		// 排序参数
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);

		// 搜索框参数
		params.put("schoolName", schoolName);
		params.put("collegeName", collegeName);
		params.put("majorName", majorName);
		params.put("className", className);
		params.put("username", username);
		params.put("name", name);

		// 获取当前用户信息
		UserInfo currentUserInfo = CurrentUserInfo.get();

		//	需要对非超管角色进行限制
		if (currentUserInfo.isSchoolManager()) {
			// 如果是管理员 , 传入管理员的学校id
			params.put("schoolId", currentUserInfo.getSchoolId());
		} else if (currentUserInfo.isTeacher()) {
			// 如果是教师 , 查看教的所有班级(如果showThisTerm为true, 筛选出当前学期的班级)
			List<Long> classEntities = classService.findByTeacherId(currentUserInfo.getId(), showThisTerm)
					.stream()
					.map(ClassEntity::getId)
					.collect(Collectors.toList());
			// 沒有教学班级 返回空
			if(classEntities.isEmpty()){
				return ResultDto.buildSuccessData(new AnyviewPageInfo<>(new LinkedList<>()));
			}
			params.put("classIds", classEntities);
		}

		return ResultDto.buildSuccessData(studentService.findByPage(pageNumber, pageSize, params));
	}

	@GetMapping("/geExerciseStudentInfo")
	public ResultDto<?> geExerciseStudentInfo(@RequestParam Long eId){
		return ResultDto.buildSuccessData(studentService.findByExerciseId(eId));
	}

	@GetMapping("/getLabExerciseStudentInfo")
	public ResultDto<?> getLabExerciseStudentInfo(@RequestParam Long eId){
		return ResultDto.buildSuccessData(studentService.findByLabExerciseId(eId));
	}

	/**
	 * 检查这个学校是否已存在相同用户名的学生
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

		// 查询相同用户名的教师
		List<Student> list = studentService.findList(params, false);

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
		return studentService.deleteAll(ids) > 0 ? ResultDto.buildSuccessMessage("删除成功") : ResultDto.buildSimpleErrorMessage("删除失败");
	}

	/**
	 * restful - get , 获取
	 * @param id
	 * @return
	 */
	@GetMapping(CommonOperation.LIST + "/{id}")
	public ResultDto<?> get(@PathVariable Long id) {
		return ResultDto.buildSuccessData(studentService.getDataById(id));
	}

	/**
	 * 用户批量上传学生数据(导入excel文件)
	 * @param file
	 * @return
	 * @throws Exception
	 */
	@PostMapping(CommonOperation.IMPORT)
	public ResultDto<?> batchImport(MultipartFile file) throws Exception {
		if (file != null && FileUtil.isExcelFile(file)) {
			if (file.isEmpty()) {
				return ResultDto.buildSimpleErrorMessage("请上传一个非空文件");
			}
			// 对这个excel文件的处理: 从用户上传的文件中, 获取学生List
			List<Student> studentList = ExcelUtil.readStudentExcelByPoi(file);

			// 设置一些基本信息
			studentList.forEach(AnyviewEntity::setNewestInfo);

			// 保存这个List(是一个业务,需要保证一致性)
			studentService.saveExcelStudentList(studentList);

			// 构造消息
			return ResultDto.buildSuccessData("成功保存" + studentList.size() + "行学生信息信息！默认密码为" + PropertyProvider.studentDefaultPassword);
		} else {
			// 非excel文件的处理
			return ResultDto.buildSimpleErrorMessage("请上传xlsx或xls文件");
		}
	}

	/**
	 * 更新单个学生
	 * @param student
	 * @param classIds
	 * @return
	 */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto<?> putUpdate(
			Student student,
			@RequestParam List<Long> classIds
	) throws Exception {
		student.setNewestInfo();
		Objects.requireNonNull(student.getId());
		studentService.update(student, classIds);
		return ResultDto.buildSuccessMessage("修改成功");
	}

	/**
	 * 新增单个学生
	 * @param student
	 * @param classIds
	 * @return
	 */
	@PostMapping(CommonOperation.OPERATE)
	public ResultDto<?> postInsert(
			Student student,
			@RequestParam List<Long> classIds
	) throws Exception {
		student.setNewestInfo();
		Objects.requireNonNull(student.getSchoolId(), "schoolId must be not null");
		return studentService.insert(student, classIds);
	}

	/**
	 * 批量初始化密码
	 * @param ids
	 * @return
	 * @throws Exception
	 */
	@PutMapping(CommonOperation.INITIALIZE)
	public ResultDto<?> initialize(@RequestParam Long[] ids) throws Exception {
		return studentService.resetPassword(ids);
	}

	/**
	 * 下载模板文件
	 * @return
	 * @throws Exception
	 */
	@GetMapping(CommonOperation.TEMPLATE)
	public ResponseEntity<?> getTemplate() throws Exception {
		return FileUtil.getClassPathFileToResponseEntity(PropertyProvider.classpathOfStudentExcel);
	}

	/**
	 * 更新学生在线时长
	 * @param onlineTime 在线时长
	 * @param token 由于前端在header添加token，只能放置在请求参数中
	 * @return
	 */
	@PostMapping("/updateOnlineTime")
	public ResultDto<String> updateLoginTime(@RequestParam("onlineTime") int onlineTime, @RequestParam("token")String token) {
		studentService.updateOnlineTime(onlineTime,token);
		return ResultDto.buildSuccessData("成功更新用户在线时长");
	}
}
