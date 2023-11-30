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
	 * @return
	 */
	@RequestMapping("/reload")
	public ResultDto<?> reloadExercise(Long[] studentIds, Long[] classIds) {
		SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
		SaveLabExercise saveLabExercise = new SaveLabExercise();
		SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
		if (studentIds!=null){
			for (Long studentId : studentIds) {
				saveCodeExercise.reloadOneStudentExercise(studentId);
				saveLabExercise.reloadOneStudentExercise(studentId);
				saveCourseExercise.reloadOneStudentExercise(studentId);
			}
		}
		if (classIds!=null){
			for (Long classId : classIds) {
				saveCodeExercise.reloadOneClassExercise(classId);
				saveLabExercise.reloadOneClassExercise(classId);
				saveCourseExercise.reloadOneClassExercise(classId);
			}
		}
		return ResultDto.buildSuccessResult();
	}

	/**
	 * @return
	 */
	@RequestMapping("/reloadAll")
	public ResultDto<?> reloadExercise() {
		SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
		SaveLabExercise saveLabExercise = new SaveLabExercise();
		SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
		classService.findAll().forEach(classEntity -> {
			saveCodeExercise.reloadOneClassExercise(classEntity.getId());
			saveLabExercise.reloadOneClassExercise(classEntity.getId());
			saveCourseExercise.reloadOneClassExercise(classEntity.getId());
		});
		return ResultDto.buildSuccessResult();
	}

	/**
	 * 更新班级的全部exercise
	 * @param classId 班级id
	 * @return
	 */
	@RequestMapping("/class/{classId}")
	public ResultDto<?> reloadClassExercise(@PathVariable Long classId) {
		SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
		saveCodeExercise.reloadOneClassExercise(classId);
		SaveLabExercise saveLabExercise = new SaveLabExercise();
		saveLabExercise.reloadOneClassExercise(classId);
		SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
		saveCourseExercise.reloadOneClassExercise(classId);
		return ResultDto.buildSuccessResult();
	}

	/**
	 * 更新班级的编程题exercise
	 * @param classId 班级id
	 * @return
	 */
	@RequestMapping("/code/class/{classId}")
	public ResultDto<?> reloadClassCodeExercise(@PathVariable Long classId) {
		SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
		saveCodeExercise.reloadOneClassExercise(classId);
		return ResultDto.buildSuccessResult();
	}

	/**
	 * 更新班级的实验题做题数据
	 * @param classId 班级id
	 * @return
	 */
	@RequestMapping("/lab/class/{classId}")
	public ResultDto<?> reloadClassLabExercise(@PathVariable Long classId) {
		SaveLabExercise saveLabExercise = new SaveLabExercise();
		saveLabExercise.reloadOneClassExercise(classId);
		return ResultDto.buildSuccessResult();
	}

	/**
	 * 更新班级的课程设计题做题数据
	 * @param classId 班级id
	 * @return
	 */
	@RequestMapping("/course/class/{classId}")
	public ResultDto<?> reloadClassCourseExercise(@PathVariable Long classId) {
		SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
		saveCourseExercise.reloadOneClassExercise(classId);
		return ResultDto.buildSuccessResult();
	}

	/**
	 * 更新学生的做题数据
	 * @param studentId 学生id
	 * @return
	 */
	@RequestMapping("/student/{studentId}")
	public ResultDto<?> reloadStudentExercise(@PathVariable Long studentId) {
		SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
		SaveLabExercise saveLabExercise = new SaveLabExercise();
		SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
		saveCodeExercise.reloadOneStudentExercise(studentId);
		saveLabExercise.reloadOneStudentExercise(studentId);
		saveCourseExercise.reloadOneStudentExercise(studentId);
		return ResultDto.buildSuccessResult();
	}

	/**
	 * 更新学生的编程题做题数据
	 * @param studentId 学生id
	 * @return
	 */
	@RequestMapping("/code/student/{studentId}")
	public ResultDto<?> reloadStudentCodeExercise(@PathVariable Long studentId) {
		SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
		saveCodeExercise.reloadOneStudentExercise(studentId);
		return ResultDto.buildSuccessResult();
	}

	/**
	 * 更新学生的实验题做题数据
	 * @param studentId 学生id
	 * @return
	 */
	@RequestMapping("/lab/student/{studentId}")
	public ResultDto<?> reloadStudentLabExercise(@PathVariable Long studentId) {
		SaveLabExercise saveLabExercise = new SaveLabExercise();
		saveLabExercise.reloadOneStudentExercise(studentId);
		return ResultDto.buildSuccessResult();
	}

	/**
	 * 更新学生的课程设计题做题数据
	 * @param studentId 学生id
	 * @return
	 */
	@RequestMapping("/course/student/{studentId}")
	public ResultDto<?> reloadStudentCourseExercise(@PathVariable Long studentId) {
		SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
		saveCourseExercise.reloadOneStudentExercise(studentId);
		return ResultDto.buildSuccessResult();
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
