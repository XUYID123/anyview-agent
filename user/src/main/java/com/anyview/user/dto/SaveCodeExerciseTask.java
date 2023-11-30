package com.anyview.user.dto;

import com.anyview.entity.*;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.utils.ApplicationHelper;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 保存班级做题数据的task
 * @author pyc & Makonike
 * @date 2020/11/18 22:25
 */
@Deprecated
public class SaveCodeExerciseTask extends SaveTaskStrategy {

	public SaveCodeExerciseTask() {
	}

	/**
	 * 初始化单个学生的做题数据
	 * @param studentId 学生id
	 * @param async     是否使用异步
	 */
	@Override
	protected void reloadOneStudentExercises(Long studentId, boolean async) {
		SaveStudentExerciseTask task = new SaveCodeExerciseTask.SaveStudentCodeExerciseTask(Objects.requireNonNull(studentId));
		// TODO: 优化屎山代码，这里会拥有两份一样的变量。同时要考虑后面课设等等作业表初始化的扩展
		// 这个就交给师弟来写吧
		this.list = task.list;
		this.studentIdList = task.studentIdList;
		this.taskName = task.taskName;
		// 加锁
		if(this.taskName == null || !tryLock(this.taskName)){
			return;
		}
		// 获取到锁, 任务开始
		try {
			if (async) {
				ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
			} else {
				task.run();
			}
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			unlock(this.taskName);
		}
	}

	/**
	 * 初始化一个班级的做题数据
	 * @param classId 班级id
	 * @param async   是否异步
	 */
	@Override
	protected void reloadOneClassExercises(Long classId, boolean async) {
		//初始化班级做题数据
		SaveClassExerciseTask task = new SaveCodeExerciseTask.SaveClassCodeExerciseTask(Objects.requireNonNull(classId));
		this.list = task.list;
		this.studentIdList = task.studentIdList;
		this.taskName = task.taskName;
		// 加锁
		if(this.taskName == null || !tryLock(this.taskName)){
			return;
		}
		// 获取到锁, 任务开始
		try {
			if (async) {
				//根据async判断是否放入线程池
				ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
			} else {
				task.run();
			}
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			unlock(this.taskName);
		}
	}

	private class SaveClassCodeExerciseTask extends SaveClassExerciseTask {
		private SaveClassCodeExerciseTask(Long classId) {
			super(classId);
		}

		@Override
		public void run() {
			SaveCodeExerciseTask.this.run();
		}
	}

	private class SaveStudentCodeExerciseTask extends SaveStudentExerciseTask {
		private SaveStudentCodeExerciseTask(Long studentId) {
			super(studentId);
		}

		@Override
		public void run() {
			SaveCodeExerciseTask.this.run();
		}
	}

	@Override
	public void run() {
		// 复用实体
		Exercise exercise = new Exercise();
		// 按课程编排id分组
		Map<Long, List<CourseArrangeAndScheme>> listMap = list.stream().collect(Collectors.groupingBy(CourseArrangeAndScheme::getCourseArrangeId));
		// 遍历 按课程编排id分组 的map
		listMap.forEach((courseArrangeId, courseArrangeAndSchemes) -> {
			// "非历史学期"的课程编排要能够进行做题数据的添加(即不仅仅局限于"当前学期")
			if (!BeanProvider.courseArrangeService.find(courseArrangeId).isPastTerm()) {
				// 遍历"非历史学期"的课程编排的 "课程编排 - 作业表" 关系, 进行添加操作
				courseArrangeAndSchemes.forEach(relation -> {
					// 根据作业表id找题目List(是作业表关联的有效的题目)
					List<Question> questionList = BeanProvider.questionService.findBySchemeId(relation.getSchemeId());
					// 遍历添加学生的做题数据
					studentIdList.forEach(studentId -> {
						// 对每个学生，获取已经添加过的做题数据Exercise
						List<Exercise> exerciseList = BeanProvider.exerciseService.findBySCV(studentId, relation.getClassId(), relation.getSchemeId());
						// 利用stream api , 获取已经添加过的题目的pid
						Set<Long> pidSet = exerciseList.stream().map(Exercise::getPid).collect(Collectors.toSet());
						// 遍历添加做题数据前 , 过滤已经添加过的题目pid , 避免无用的添加(减少数据库IO)
						questionList.stream().filter(question -> !pidSet.contains(question.getId())).forEach(question -> {
							exercise.setVid(relation.getSchemeId());
							exercise.setSid(studentId);
							exercise.setPid(question.getId());
							exercise.setCid(relation.getClassId());
							// 底层需要使用insert ignore into, 防止插入出错
							BeanProvider.exerciseService.insert(exercise);
						});
					});
				});
			}
		});
	}
}
