package com.anyview.user.controller;

import com.anyview.constants.QuestionEnum;
import com.anyview.dto.ResultDto;
import com.anyview.user.dto.SaveExerciseTask;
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
	 * @param studentIds
	 * @param classIds
	 * @return
	 */
	@RequestMapping("/reload")
	public ResultDto<?> reloadExercise(
			Long[] studentIds,
			Long[] classIds
	) {
		if (studentIds != null) {
			for (Long studentId : studentIds) {
				SaveExerciseTask.reloadOneStudentExercisesByAsync(studentId);
			}
		}
		if (classIds != null) {
			for (Long classId : classIds) {
				SaveExerciseTask.reloadOneClassExercisesByAsync(classId, QuestionEnum.questionKind.CODE_QUESTION.getValue());
			}
		}
		return SaveExerciseTask.getCurrentReport();
	}

	@RequestMapping("/reloadAll")
	public ResultDto<?> reloadExercise() {
		classService.findAll().forEach(classEntity -> SaveExerciseTask.reloadOneClassExercisesByAsync(classEntity.getId(), QuestionEnum.questionKind.CODE_QUESTION.getValue()));
		return SaveExerciseTask.getCurrentReport();
	}

	/**
	 * 更新班级的做题数据
	 * @param classId
	 * @return
	 */
	@RequestMapping("/class/{classId}")
	public ResultDto<?> reloadClassExercise(@PathVariable Long classId,
											@RequestParam(value = "type", required = false, defaultValue = "1") Integer type) {
		// 执行异步任务
		SaveExerciseTask.reloadOneClassExercisesByAsync(classId, type);
		// 返回报告
		return SaveExerciseTask.getCurrentReport();
	}

	/**
	 * 更新班级的做题数据
	 * @param studentId
	 * @return
	 */
	@RequestMapping("/student/{studentId}")
	public ResultDto<?> reloadStudentExercise(@PathVariable Long studentId) {
		// 执行异步任务
		SaveExerciseTask.reloadOneStudentExercisesByAsync(studentId);
		// 返回报告
		return SaveExerciseTask.getCurrentReport();
	}

	/**
	 * 获取任务报告
	 * @return
	 */
	@RequestMapping("/report")
	public ResultDto<?> getReport() {
		return SaveExerciseTask.getCurrentReport();
	}

}
