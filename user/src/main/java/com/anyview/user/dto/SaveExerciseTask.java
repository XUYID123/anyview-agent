package com.anyview.user.dto;

import com.alibaba.nacos.common.utils.ConcurrentHashSet;
import com.anyview.dto.ResultDto;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.entity.Student;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.utils.ApplicationHelper;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 保存班级做题数据的task
 * @author pyc
 * @date 2020/11/18 22:25
 */
public class SaveExerciseTask implements Runnable {

	/**
	 * 最多展示的任务的数量
	 */
	private static final int MAX_SHOW_SIZE = 10;

	/**
	 * 用于给前端轮询的map , 取消websocket
	 */
	private static final Set<String> INITIALING_SET = new ConcurrentHashSet<>();

	/**
	 * 课程编排 - 作业表关系
	 */
	protected List<CourseArrangeAndScheme> list;

	/**
	 * 班级实体 关联的 学生的idList
	 */
	protected List<Long> studentIdList;

	/**
	 * 任务名字 (其实就是班级/学生名字)
	 */
	protected String taskName;

	/**
	 * 内部成员私有的构造器 , 防止外部调用
	 */
	private SaveExerciseTask() {
	}

	/**
	 * 返回当前正在初始化的班级的报告
	 * @return
	 */
	public static ResultDto<?> getCurrentReport() {
		List<String> taskNameList = new ArrayList<>(INITIALING_SET);
		int size = taskNameList.size();
		return size > 0 ?
				ResultDto.buildSuccessData("正在初始化：" + StringUtils.join(taskNameList.subList(0, Math.min(size, MAX_SHOW_SIZE)), "、") + (size > MAX_SHOW_SIZE ? "、......" : "")) :
				ResultDto.buildSuccessResult();
	}


	/**
	 * 锁上对应名字的任务
	 * @param taskName
	 */
	private static boolean tryLock(String taskName) {
		return INITIALING_SET.add(taskName);
	}

	/**
	 * 解锁对应名字的任务
	 * @param taskName
	 */
	private static void unlock(String taskName) {
		INITIALING_SET.remove(taskName);
	}

	/**
	 * 初始化单个学生的做题数据
	 * @param studentId 学生id
	 * @param async     是否使用异步
	 */
	private static void reloadOneStudentExercises(
			Long studentId,
			boolean async
	) {
		SaveStudentExerciseTask task = new SaveStudentExerciseTask(Objects.requireNonNull(studentId));
		if (async) {
			ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
		} else {
			task.run();
		}
	}

	/**
	 * 异步初始化
	 * @param studentId
	 */
	public static void reloadOneStudentExercisesByAsync(Long studentId) {
		reloadOneStudentExercises(studentId, true);
	}

	/**
	 * 同步初始化
	 * @param studentId
	 */
	public static void reloadOneStudentExercisesBySync(Long studentId) {
		reloadOneStudentExercises(studentId, false);
	}


	/**
	 * 初始化一个班级的做题数据
	 * @param classId
	 * @param async
	 */
	private static void reloadOneClassExercises(
			Long classId,
			boolean async
	) {
		//初始化班级做题数据
		SaveClassExerciseTask task = new SaveClassExerciseTask(Objects.requireNonNull(classId));
		if (async) {
			//根据async判断是否放入线程池
			ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
		} else {
			task.run();
		}
	}

	/**
	 * 异步
	 * @param classId
	 */
	public static void reloadOneClassExercisesByAsync(Long classId) {
		reloadOneClassExercises(classId, true);
	}

	/**
	 * 同步
	 * @param classId
	 */
	public static void reloadOneClassExercisesBySync(Long classId) {
		reloadOneClassExercises(classId, false);
	}


	private static class SaveClassExerciseTask extends SaveExerciseTask {

		private SaveClassExerciseTask(Long classId) {
			super();
			list = BeanProvider.courseArrangeAndSchemeService.findByClassId(classId);
			// list为非空 , 才从数据库中继续获取数据
			if(!list.isEmpty()){
				taskName = Objects.requireNonNull(BeanProvider.classService.find(classId).getName());
				studentIdList = BeanProvider.studentService.findByClassId(classId)
						.stream()
						.map(Student::getId)
						.collect(Collectors.toList());
			}else{
				taskName = null;
				studentIdList = Collections.emptyList();
			}
		}
	}

	private static class SaveStudentExerciseTask extends SaveExerciseTask {

		/**
		 * 构造器
		 * @param studentId
		 */
		public SaveStudentExerciseTask(Long studentId) {
			super();
			list = BeanProvider.courseArrangeAndSchemeService.findByStudentId(studentId);
			// list为非空 , 才从数据库中继续获取数据
			if(!list.isEmpty()){
				taskName = Objects.requireNonNull(BeanProvider.studentService.find(studentId).getName());
				studentIdList = Collections.singletonList(studentId);
			}else{
				taskName = null;
				studentIdList = Collections.emptyList();
			}
		}
	}

	@Override
	public void run() {
		// 防止重复执行 或者 没有数据进行遍历的情况下, 直接返回
		if (list.isEmpty()) {
			return;
		}
		// 加锁
		if(!tryLock(taskName)){
			return;
		}
		// 获取到锁, 任务开始
		try {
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

							// 对每个学生, 获取已经添加过的做题数据Exercise
							List<Exercise> exerciseList = BeanProvider.exerciseService.findBySCV(studentId, relation.getClassId(), relation.getSchemeId());

							// 关于这个学生已经添加过的题目的pid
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

		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			// 任务结束, 解锁
			unlock(taskName);
		}
	}
}
