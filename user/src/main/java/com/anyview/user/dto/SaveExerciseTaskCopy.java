package com.anyview.user.dto;

import com.anyview.constants.QuestionEnum;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.utils.ApplicationHelper;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 保存班级做题数据的task
 * @author pyc
 * @date 2020/11/18 22:25
 */
@Deprecated
public class SaveExerciseTaskCopy {
//
//    /**
//     * 最多展示的任务的数量
//     */
//    private static final int MAX_SHOW_SIZE = 10;
//
//    /**
//     * 用于给前端轮询的map , 取消websocket
//     */
//    private static final Map<String, AtomicInteger> INITIAL_MAP = new ConcurrentHashMap<>();
//
//    /**
//     * 课程编排 - 作业表关系
//     */
//    protected List<CourseArrangeAndScheme> list;
//
//    /**
//     * 班级实体 关联的 学生的idList
//     */
//    protected List<Long> studentIdList;
//
//    /**
//     * 任务名字 (其实就是班级/学生名字)
//     */
//    protected String taskName;
//
//    /**
//     * 初始化作业表的类型
//     * 1-普通编程题
//     * 3-实验题
//     */
//    protected Integer type;
//
//    /**
//     * 内部成员私有的构造器 , 防止外部调用
//     */
//    private SaveExerciseTaskCopy() {
//    }
//
//    /**
//     * 这个班级的初始化任务是否正在运行
//     * <p>
//     * 多线程设计模式: Balking模式(犹豫模式) --> 当已经存在线程执行"相同任务"时, 放弃当前任务
//     * </p>
//     * @return
//     */
//    private boolean isTaskRunning() {
//        AtomicInteger taskCount = INITIAL_MAP.get(taskName);
//        return taskCount != null && taskCount.get() > 0;
//    }
//
//    /**
//     * 返回当前正在初始化的班级的报告
//     * @return
//     */
//    public static ResultDto<?> getCurrentReport() {
//        List<String> taskNameList = new ArrayList<>();
//        INITIAL_MAP.forEach((k, v) -> {
//            if (v.get() > 0) {
//                taskNameList.add(k);
//            }
//        });
//
//        int size = taskNameList.size();
//        return size > 0 ?
//                ResultDto.buildSuccessData("正在初始化：" + StringUtils.join(taskNameList.stream().limit(MAX_SHOW_SIZE).collect(Collectors.toList()), "、") + (size > MAX_SHOW_SIZE ? "、......" : "")) :
//                ResultDto.buildSuccessResult();
//    }
//
//
//    /**
//     * 对应名字的任务数量 + 1
//     * @param taskName
//     */
//    private static void increaseTaskCount(String taskName) {
//        AtomicInteger taskCount = INITIAL_MAP.compute(taskName, (k, v) -> v == null ? new AtomicInteger() : v);
//        taskCount.incrementAndGet();
//    }
//
//    /**
//     * 对应名字的任务数量 - 1
//     * @param taskName
//     */
//    private static void decreaseTaskCount(String taskName) {
//        AtomicInteger taskCount = Objects.requireNonNull(INITIAL_MAP.get(taskName));
//        taskCount.decrementAndGet();
//    }
//
//    /**
//     * 初始化单个学生的做题数据
//     * @param studentId 学生id
//     * @param async     是否使用异步
//     */
//    private static void reloadOneStudentExercises(
//            Long studentId,
//            boolean async
//    ) {
//        SaveStudentExerciseTask task = new SaveStudentExerciseTask(Objects.requireNonNull(studentId));
//        if (async) {
//            ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
//        } else {
//            task.run();
//        }
//    }
//
//    /**
//     * 异步初始化
//     * @param studentId
//     */
//    public static void reloadOneStudentExercisesByAsync(Long studentId) {
//        reloadOneStudentExercises(studentId, true);
//    }
//
//    /**
//     * 同步初始化
//     * @param studentId
//     */
//    public static void reloadOneStudentExercisesBySync(Long studentId) {
//        reloadOneStudentExercises(studentId, false);
//    }
//
//
//    /**
//     * 初始化一个班级的做题数据
//     * @param classId
//     * @param async
//     */
//    private static void reloadOneClassExercises(
//            Long classId,
//            boolean async
//    ) {
//        //初始化班级做题数据
//        SaveClassExerciseTask task = new SaveClassExerciseTask(Objects.requireNonNull(classId), QuestionEnum.questionKind.CODE_QUESTION.getValue());
//        if (async) {
//            //根据async判断是否放入线程池
//            ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
//        } else {
//            task.run();
//        }
//    }
//
//    /**
//     * 初始化一个班级的做题数据
//     * @param classId 班级id
//     * @param async   异步与否
//     */
//    private static void reloadOneClassLabExercises(
//            Long classId,
//            boolean async
//    ) {
//        //初始化班级做题数据
//        SaveClassExerciseTask task = new SaveClassExerciseTask(Objects.requireNonNull(classId), QuestionEnum.questionKind.LAB_QUESTION.getValue());
//        if (async) {
//            //根据async判断是否放入线程池
//            ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
//        } else {
//            task.run();
//        }
//    }
//
//    /**
//     * 异步
//     * @param classId 班级id
//     * @param type	  题目表类型
//     */
//    public static void reloadOneClassExercisesByAsync(Long classId, Integer type) {
//        if (Integer.valueOf(QuestionEnum.questionKind.CODE_QUESTION.getValue()).equals(type)) {
//            reloadOneClassExercises(classId, true);
//        } else if(Integer.valueOf(QuestionEnum.questionKind.LAB_QUESTION.getValue()).equals(type)) {
//            reloadOneClassLabExercises(classId, true);
//        }
//    }
//
//    /**
//     * 同步
//     * @param classId 班级id
//     * @param type    题目表类型
//     */
//    public static void reloadOneClassExercisesBySync(Long classId, Integer type) {
//        if (Integer.valueOf(QuestionEnum.questionKind.CODE_QUESTION.getValue()).equals(type)) {
//            reloadOneClassExercises(classId, false);
//        } else if(Integer.valueOf(QuestionEnum.questionKind.LAB_QUESTION.getValue()).equals(type)) {
//            reloadOneClassLabExercises(classId, false);
//        }
//    }
//
//
//    private static class SaveClassExerciseTask extends SaveExerciseTaskCopy {
//
//        private SaveClassExerciseTask(Long classId) {
//            super();
//            list = BeanProvider.courseArrangeAndSchemeService.findByClassId(classId);
//            // list为非空 , 才从数据库中继续获取数据
//            if(!list.isEmpty()){
//                taskName = Objects.requireNonNull(BeanProvider.classService.find(classId).getName());
//                studentIdList = BeanProvider.studentService.findByClassId(classId)
//                        .stream()
//                        .map(Student::getId)
//                        .collect(Collectors.toList());
//            }else{
//                taskName = null;
//                studentIdList = Collections.emptyList();
//            }
//        }
//
//        private SaveClassExerciseTask(Long classId, Integer type) {
//            this(classId);
//            this.type = type;
//        }
//    }
//
//    private static class SaveStudentExerciseTask extends SaveExerciseTaskCopy {
//
//        /**
//         * 构造器
//         * @param studentId
//         */
//        public SaveStudentExerciseTask(Long studentId) {
//            super();
//            list = BeanProvider.courseArrangeAndSchemeService.findByStudentId(studentId);
//            // list为非空 , 才从数据库中继续获取数据
//            if(!list.isEmpty()){
//                taskName = Objects.requireNonNull(BeanProvider.studentService.find(studentId).getName());
//                studentIdList = Collections.singletonList(studentId);
//            }else{
//                taskName = null;
//                studentIdList = Collections.emptyList();
//            }
//        }
//    }
//
//    @Override
//    public void run() {
//        // 防止重复执行 或者 没有数据进行遍历的情况下, 直接返回
//        if (isTaskRunning() || list.isEmpty()) {
//            return;
//        }
//        // 任务开始 , 任务数量 + 1
//        increaseTaskCount(taskName);
//        try {
//            if (Integer.valueOf(QuestionEnum.questionKind.CODE_QUESTION.getValue()).equals(this.type)) {
//                // 复用实体
//                Exercise exercise = new Exercise();
//
//                // 按课程编排id分组
//                Map<Long, List<CourseArrangeAndScheme>> listMap = list.stream().collect(Collectors.groupingBy(CourseArrangeAndScheme::getCourseArrangeId));
//
//                // 遍历 按课程编排id分组 的map
//                listMap.forEach((courseArrangeId, courseArrangeAndSchemes) -> {
//
//                    // "非历史学期"的课程编排要能够进行做题数据的添加(即不仅仅局限于"当前学期")
//                    if (!BeanProvider.courseArrangeService.find(courseArrangeId).isPastTerm()) {
//
//                        // 遍历"非历史学期"的课程编排的 "课程编排 - 作业表" 关系, 进行添加操作
//                        courseArrangeAndSchemes.forEach(relation -> {
//
//                            // 根据作业表id找题目List(是作业表关联的有效的题目)
//                            List<Question> questionList = BeanProvider.questionService.findBySchemeId(relation.getSchemeId());
//
//                            // 遍历添加学生的做题数据(循环次数为 学生个数*题目数量 )
//                            studentIdList.forEach(studentId -> {
//
//                                // 获取已经添加过的做题数据Exercise
//                                List<Exercise> exerciseList = BeanProvider.exerciseService.findBySCV(studentId, relation.getClassId(), relation.getSchemeId());
//
//                                // 利用stream api , 获取已经添加过的题目的pid
//                                List<Long> pidList = exerciseList.stream().map(Exercise::getPid).collect(Collectors.toList());
//
//                                // 遍历添加做题数据前 , 过滤已经添加过的题目pid , 避免无用的添加
//                                questionList.stream().processorAbstract(question -> !pidList.contains(question.getId())).forEach(question -> {
//
//                                    exercise.setVid(relation.getSchemeId());
//                                    exercise.setSid(studentId);
//                                    exercise.setPid(question.getId());
//                                    exercise.setCid(relation.getClassId());
//                                    // exerciseService 底层sql用的是insert ignore , 就不怕插入出错了
//                                    BeanProvider.exerciseService.insert(exercise);
//
//                                });
//
//                            });
//                        });
//                    }
//
//                });
//            } else if(Integer.valueOf(QuestionEnum.questionKind.LAB_QUESTION.getValue()).equals(this.type)) {
//                // 复用实体
//                LabExercise exercise = new LabExercise();
//
//                // 按课程编排id分组
//                Map<Long, List<CourseArrangeAndScheme>> listMap = list.stream().collect(Collectors.groupingBy(CourseArrangeAndScheme::getCourseArrangeId));
//
//                // 遍历 按课程编排id分组 的map
//                listMap.forEach((courseArrangeId, courseArrangeAndSchemes) -> {
//
//                    // "非历史学期"的课程编排要能够进行做题数据的添加(即不仅仅局限于"当前学期")
//                    if (!BeanProvider.courseArrangeService.find(courseArrangeId).isPastTerm()) {
//
//                        // 遍历"非历史学期"的课程编排的 "课程编排 - 作业表" 关系, 进行添加操作
//                        courseArrangeAndSchemes.forEach(relation -> {
//
//                            // 根据作业表id找题目List(是作业表关联的有效的题目)
//                            List<LabQuestion> labQuestionList = BeanProvider.questionService.findLabBySchemeId(relation.getSchemeId());
//
//                            // 遍历添加学生的做题数据(循环次数为 学生个数*题目数量 )
//                            studentIdList.forEach(studentId -> {
//
//                                // 获取已经添加过的做题数据Exercise
//                                List<LabExercise> exerciseList = BeanProvider.labExerciseService.findBySCV(studentId, relation.getClassId(), relation.getSchemeId());
//
//                                // 利用stream api , 获取已经添加过的题目的pid
//                                List<Long> pidList = exerciseList.stream().map(LabExercise::getQuestionId).collect(Collectors.toList());
//                                labQuestionList.stream().processorAbstract(question -> !pidList.contains(question.getId())).forEach(q -> {
//                                    exercise.setSchemeId(relation.getSchemeId());
//                                    exercise.setStudentId(studentId);
//                                    exercise.setQuestionId(q.getId());
//                                    exercise.setClassId(relation.getClassId());
//                                    // exerciseService 底层sql用的是insert ignore , 就不怕插入出错了
//                                    BeanProvider.labExerciseService.insertWithNotCheck(exercise);
//                                });
//
//                            });
//                        });
//                    }
//
//                });
//            }
//
//        } catch (Exception e) {
//            e.printStackTrace();
//        } finally {
//            // 任务结束 , 任务数量 - 1
//            decreaseTaskCount(taskName);
//        }
//    }
}
