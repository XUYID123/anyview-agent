package com.anyview.user.controller;

import com.anyview.dto.ResultDto;
import com.anyview.user.dto.SaveCodeExerciseTask;
import com.anyview.user.dto.SaveCourseDesignExerciseTask;
import com.anyview.user.dto.SaveExerciseTaskContext;
import com.anyview.user.dto.SaveLabExerciseTask;
import com.anyview.user.init.ExerciseInit;
import com.anyview.user.init.SaveCodeExercise;
import com.anyview.user.init.SaveCourseExercise;
import com.anyview.user.init.SaveLabExercise;
import com.anyview.user.service.ClassService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 做题数据相关
 * @author pyc
 * @date 2020/11/19 10:37
 */
@RestController
@RequestMapping("/exercise")
public class ExerciseController {

	@Autowired
	private ClassService classService;

	/**
	 * 共同接口
	 * @param studentIds 学生id集合
	 * @param classIds   班级id集合
	 * @return 初始化报告
	 */
	@RequestMapping("/reload")
	public ResultDto<?> reloadExercise(Long[] studentIds, Long[] classIds) {
		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
		if (studentIds != null) {
			for (Long studentId : studentIds) {
				context.setTask(new SaveCodeExerciseTask());
				context.reloadOneStudentExercisesByAsync(studentId);
				context.setTask(new SaveLabExerciseTask());
				context.reloadOneStudentExercisesByAsync(studentId);
			}
		}
		if (classIds != null) {
			for (Long classId : classIds) {
				context.setTask(new SaveCodeExerciseTask());
				context.reloadOneClassExercisesByAsync(classId);
				context.setTask(new SaveLabExerciseTask());
				context.reloadOneClassExercisesByAsync(classId);
			}
		}
		return context.getCurrentReport();
	}

	/**
	 * @return 初始化报告结果集
	 */
	@RequestMapping("/reloadAll")
	public ResultDto<?> reloadExercise() {
		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
		classService.findAll().forEach(classEntity -> {
			// TODO: 性能优化
			context.setTask(new SaveCodeExerciseTask());
			context.reloadOneClassExercisesByAsync(classEntity.getId());
			context.setTask(new SaveLabExerciseTask());
			context.reloadOneClassExercisesByAsync(classEntity.getId());
		});
		return context.getCurrentReport();
	}

	/**
	 * 更新班级的exercise做题数据
	 * @param classId 班级id
	 * @return 初始化报告
	 */
	@RequestMapping("/class/{classId}")
	public ResultDto<?> reloadClassExercise(@PathVariable Long classId) {
//		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
//		context.setTask(new SaveCodeExerciseTask());
//		// 执行异步任务
//		context.reloadOneClassExercisesByAsync(classId);
//		context.setTask(new SaveLabExerciseTask());
//		context.reloadOneClassExercisesByAsync(classId);
//		context.setTask(new SaveCourseDesignExerciseTask());
//		context.reloadOneClassExercisesByAsync(classId);
//		// 返回报告
//		return context.getCurrentReport();

		SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
		saveCodeExercise.reloadOneClassExercise(classId);
		SaveLabExercise saveLabExercise = new SaveLabExercise();
		saveLabExercise.reloadOneClassExercise(classId);
		SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
		saveCourseExercise.reloadOneClassExercise(classId);
		return ResultDto.buildSuccessResult();
	}

	/**
	 * 更新班级的exercise做题数据
	 * @param classId 班级id
	 * @return 初始化报告
	 */
	@RequestMapping("/code/class/{classId}")
	public ResultDto<?> reloadClassCodeExercise(@PathVariable Long classId) {
		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
		context.setTask(new SaveCodeExerciseTask());
		// 执行异步任务
		context.reloadOneClassExercisesByAsync(classId);
		// 返回报告
		return context.getCurrentReport();
	}

	/**
	 * 更新班级的实验题做题数据
	 * @param classId 班级id
	 * @return 初始化报告
	 */
	@RequestMapping("/lab/class/{classId}")
	public ResultDto<?> reloadClassLabExercise(@PathVariable Long classId) {
		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
		context.setTask(new SaveLabExerciseTask());
		// 执行异步任务
		context.reloadOneClassExercisesByAsync(classId);
		// 返回报告
		return context.getCurrentReport();
	}

	/**
	 * 更新班级的做题数据
	 * @param studentId 学生id
	 * @return 初始化进度报告
	 */
	@RequestMapping("/student/{studentId}")
	public ResultDto<?> reloadStudentExercise(@PathVariable Long studentId) {
		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
		context.setTask(new SaveCodeExerciseTask());
		// 执行异步任务
		context.reloadOneStudentExercisesByAsync(studentId);
		context.setTask(new SaveLabExerciseTask());
		context.reloadOneStudentExercisesByAsync(studentId);
		// 返回报告
		return context.getCurrentReport();
	}

	/**
	 * 更新班级的做题数据
	 * @param studentId 学生id
	 * @return 初始化进度报告
	 */
	@RequestMapping("/code/student/{studentId}")
	public ResultDto<?> reloadStudentCodeExercise(@PathVariable Long studentId) {
		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
		context.setTask(new SaveCodeExerciseTask());
		// 执行异步任务
		context.reloadOneStudentExercisesByAsync(studentId);
		// 返回报告
		return context.getCurrentReport();
	}

	/**
	 * 更新班级的做题数据
	 * @param studentId 学生id
	 * @return 初始化进度报告
	 */
	@RequestMapping("/lab/student/{studentId}")
	public ResultDto<?> reloadStudentLabExercise(@PathVariable Long studentId) {
		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
		context.setTask(new SaveLabExerciseTask());
		// 执行异步任务
		context.reloadOneStudentExercisesByAsync(studentId);
		// 返回报告
		return context.getCurrentReport();
	}

	/**
	 * 获取任务报告
	 * @return 初始化进度报告
	 */
	@RequestMapping("/report")
	public ResultDto<?> getReport() {
		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
		return context.getCurrentReport();
	}

}
