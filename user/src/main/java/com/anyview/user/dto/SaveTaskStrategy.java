package com.anyview.user.dto;

import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Student;
import com.anyview.user.provider.BeanProvider;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 策略
 * @author Makonike
 * @date 2022-06-02 11:09
 **/
@Deprecated
public abstract class SaveTaskStrategy implements Runnable {

    /** 课程编排 - 作业表关系 **/
    protected List<CourseArrangeAndScheme> list;

    /** 班级实体 关联的 学生的idList **/
    protected List<Long> studentIdList;

    /** 任务名字 (其实就是班级/学生名字) **/
    protected String taskName;

    protected SaveTaskStrategy(){

    }

    @Override
    public void run() {

    }

    /**
     * 初始化单个学生的做题数据
     * @param studentId 学生id
     * @param async     是否使用异步
     */
    protected void reloadOneStudentExercises(Long studentId, boolean async) {

    }

    /**
     * 锁上对应名字的任务
     * @param taskName 任务名
     */
    protected static boolean tryLock(String taskName) {
        return SaveExerciseTaskContext.INITIALING_SET.add(taskName);
    }

    /**
     * 对应名字的任务数量 - 1
     * @param taskName 任务名
     */
    protected static void unlock(String taskName) {
        SaveExerciseTaskContext.INITIALING_SET.remove(taskName);
    }

    /**
     * 初始化一个班级的做题数据
     * @param classId 班级id
     * @param async   是否异步
     */
    protected void reloadOneClassExercises(Long classId, boolean async) {

    }

    protected static class SaveClassExerciseTask extends SaveTaskStrategy {
        protected SaveClassExerciseTask(Long classId) {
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

    protected static class SaveStudentExerciseTask extends SaveTaskStrategy {
        protected SaveStudentExerciseTask(Long studentId) {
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



}
