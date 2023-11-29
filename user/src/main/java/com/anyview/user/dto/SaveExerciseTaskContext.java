package com.anyview.user.dto;

import com.alibaba.nacos.common.utils.ConcurrentHashSet;
import com.anyview.dto.ResultDto;
import com.anyview.user.utils.ApplicationHelper;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 上下文
 * @author Makonike
 * @date 2022-06-02 10:52
 **/
@Deprecated
public class SaveExerciseTaskContext {

    /** 最多展示的任务的数量 **/
    private static final int MAX_SHOW_SIZE = 10;

    /** 用于给前端轮询的map , 取消websocket **/
    public static final Set<String> INITIALING_SET = new ConcurrentHashSet<>();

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
        task.reloadOneStudentExercises(studentId, true);
    }

    /**
     * 同步初始化
     * @param studentId 学生id
     */
    public void reloadOneStudentExercisesBySync(Long studentId) {
        task.reloadOneStudentExercises(studentId, false);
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
        List<String> taskNameList = new ArrayList<>(INITIALING_SET);
        int size = taskNameList.size();
        return size > 0 ?
            ResultDto.buildSuccessData("正在初始化：" + StringUtils.join(taskNameList.subList(0, Math.min(size, MAX_SHOW_SIZE)), "、") + (size > MAX_SHOW_SIZE ? "、......" : "")) :
            ResultDto.buildSuccessResult();
    }


    /**
     * 对应名字的任务数量 - 1
     * @param taskName 任务名
     */
    private static void unlock(String taskName) {
        INITIALING_SET.remove(taskName);
    }

    /**
     * 初始化单个学生的做题数据
     * @param studentId 学生id
     * @param async     是否使用异步
     */
    private static void reloadOneStudentExercises(Long studentId, boolean async) {

    }

}
