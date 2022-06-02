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
public class SaveLabExerciseTask extends SaveTaskStrategy{

    public SaveLabExerciseTask() {
    }

    /**
     * 初始化单个学生的做题数据
     * @param studentId 学生id
     * @param async     是否使用异步
     */
    @Override
    protected void reloadOneStudentExercises(Long studentId, boolean async) {
        SaveStudentExerciseTask task = new SaveStudentLabExerciseTask(Objects.requireNonNull(studentId));
        this.list = task.list;
        this.studentIdList = task.studentIdList;
        this.taskName = task.taskName;
        if (async) {
            ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
        } else {
            task.run();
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
        SaveClassExerciseTask task = new SaveClassLabExerciseTask(Objects.requireNonNull(classId));
        this.list = task.list;
        this.studentIdList = task.studentIdList;
        this.taskName = task.taskName;
        if (async) {
            //根据async判断是否放入线程池
            ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
        } else {
            task.run();
        }
    }

    private class SaveClassLabExerciseTask extends SaveClassExerciseTask {
        private SaveClassLabExerciseTask(Long classId) {
            super(classId);
        }

        @Override
        public void run() {
            run2();
        }
    }

    private class SaveStudentLabExerciseTask extends SaveStudentExerciseTask {
        private SaveStudentLabExerciseTask(Long studentId) {
            super(studentId);
        }

        @Override
        public void run() {
            run2();
        }
    }

    @Override
    public void run() {

    }

    public void run2() {
        // 复用实体
        LabExercise exercise = new LabExercise();
        // 按课程编排id分组
        Map<Long, List<CourseArrangeAndScheme>> listMap = list.stream().collect(Collectors.groupingBy(CourseArrangeAndScheme::getCourseArrangeId));
        // 遍历 按课程编排id分组 的map
        listMap.forEach((courseArrangeId, courseArrangeAndSchemes) -> {

            // "非历史学期"的课程编排要能够进行做题数据的添加(即不仅仅局限于"当前学期")
            if (!BeanProvider.courseArrangeService.find(courseArrangeId).isPastTerm()) {

                // 遍历"非历史学期"的课程编排的 "课程编排 - 作业表" 关系, 进行添加操作
                courseArrangeAndSchemes.forEach(relation -> {
                    // 根据作业表id找题目List(是作业表关联的有效的题目)
                    List<LabQuestion> labQuestionList = BeanProvider.questionService.findLabBySchemeId(relation.getSchemeId());
                    // 遍历添加学生的做题数据(循环次数为 学生个数*题目数量 )
                    studentIdList.forEach(studentId -> {
                        // 获取已经添加过的做题数据Exercise
                        List<LabExercise> exerciseList = BeanProvider.labExerciseService.findBySCV(studentId, relation.getClassId(), relation.getSchemeId());
                        // 利用stream api , 获取已经添加过的题目的pid
                        List<Long> pidList = exerciseList.stream().map(LabExercise::getQuestionId).collect(Collectors.toList());
                        labQuestionList.stream().filter(question -> !pidList.contains(question.getId())).forEach(q -> {
                            exercise.setSchemeId(relation.getSchemeId());
                            exercise.setStudentId(studentId);
                            exercise.setQuestionId(q.getId());
                            exercise.setClassId(relation.getClassId());
                            // exerciseService 底层sql用的是insert ignore , 就不怕插入出错了
                            BeanProvider.labExerciseService.insertWithNotCheck(exercise);
                        });

                    });
                });
            }

        });
    }
}
