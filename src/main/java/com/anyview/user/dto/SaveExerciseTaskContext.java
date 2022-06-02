package com.anyview.user.dto;

import com.anyview.dto.ResultDto;
import com.anyview.user.utils.ApplicationHelper;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 上下文
 * @author Makonike
 * @date 2022-06-02 10:52
 **/
public class SaveExerciseTaskContext {

    /** 最多展示的任务的数量 **/
    private static final int MAX_SHOW_SIZE = 10;

    /** 用于给前端轮询的map , 取消websocket **/
    private static final Map<String, AtomicInteger> INITIAL_MAP = new ConcurrentHashMap<>();

    /** 策略 **/
    private SaveTaskStrategy task;

    public void setTask(SaveTaskStrategy task) {
        this.task = task;
    }

    public void executeTask() {

    }

    /**
     * 异步初始化
     * @param studentId 学生id
     */
    public void reloadOneStudentExercisesByAsync(Long studentId) {
        // 防止重复执行 或者 没有数据进行遍历的情况下, 直接返回
        if (isTaskRunning() || task.list.isEmpty()) {
            return;
        }
        // 任务开始 , 任务数量 + 1
        increaseTaskCount(task.taskName);
        try {
            task.reloadOneStudentExercises(studentId, true);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            decreaseTaskCount(task.taskName);
        }
    }

    /**
     * 同步初始化
     * @param studentId 学生id
     */
    public void reloadOneStudentExercisesBySync(Long studentId) {
        // 防止重复执行 或者 没有数据进行遍历的情况下, 直接返回
        if (isTaskRunning() || task.list.isEmpty()) {
            return;
        }
        // 任务开始 , 任务数量 + 1
        increaseTaskCount(task.taskName);
        try {
            task.reloadOneStudentExercises(studentId, false);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            decreaseTaskCount(task.taskName);
        }
    }

    /**
     * 异步
     * @param classId 班级id
     */
    public void reloadOneClassExercisesByAsync(Long classId) {
        task.reloadOneClassExercises(classId, true);
    }

    /**
     * 同步
     * @param classId 班级id
     */
    public void reloadOneClassExercisesBySync(Long classId) {
        task.reloadOneClassExercises(classId, false);
    }

    /**
     * 返回当前正在初始化的班级的报告
     * @return 当前初始化报告
     */
    public ResultDto<?> getCurrentReport() {
        List<String> taskNameList = new ArrayList<>();
        INITIAL_MAP.forEach((k, v) -> {
            if (v.get() > 0) {
                taskNameList.add(k);
            }
        });

        int size = taskNameList.size();
        return size > 0 ?
                ResultDto.buildSuccessData("正在初始化：" + StringUtils.join(taskNameList.stream().limit(MAX_SHOW_SIZE).collect(Collectors.toList()), "、") + (size > MAX_SHOW_SIZE ? "、......" : "")) :
                ResultDto.buildSuccessResult();
    }

    /**
     * 对应名字的任务数量 + 1
     * @param taskName 任务名
     */
    private static void increaseTaskCount(String taskName) {
        AtomicInteger taskCount = INITIAL_MAP.compute(taskName, (k, v) -> v == null ? new AtomicInteger() : v);
        taskCount.incrementAndGet();
    }

    /**
     * 对应名字的任务数量 - 1
     * @param taskName 任务名
     */
    private static void decreaseTaskCount(String taskName) {
        AtomicInteger taskCount = Objects.requireNonNull(INITIAL_MAP.get(taskName));
        taskCount.decrementAndGet();
    }

    /**
     * 这个班级的初始化任务是否正在运行
     * <p>
     * 多线程设计模式: Balking模式(犹豫模式) --> 当已经存在线程执行"相同任务"时, 放弃当前任务
     * </p>
     * @return 正在运行返回true else return false
     */
    private boolean isTaskRunning() {
        AtomicInteger taskCount = INITIAL_MAP.get(task.taskName);
        return taskCount != null && taskCount.get() > 0;
    }


    /**
     * 初始化单个学生的做题数据
     * @param studentId 学生id
     * @param async     是否使用异步
     */
    private static void reloadOneStudentExercises(Long studentId, boolean async) {

    }

}
