package com.anyview.user.dto;

import com.anyview.constants.PracticeEnum;
import com.anyview.constants.SchemeEnum;
import com.anyview.entity.*;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.utils.ApplicationHelper;
import org.springframework.context.annotation.Bean;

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
        SaveClassExerciseTask task = new SaveClassLabExerciseTask(Objects.requireNonNull(classId));
        this.list = task.list;
        this.studentIdList = task.studentIdList;
        this.taskName = task.taskName;
        // 加锁, 此处有些班级没有课程编排与作业表关联，可能会导致空指针异常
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
        PracticeQuestionExercise pqe = new PracticeQuestionExercise();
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
                    // 遍历添加学生的做题数据
                    studentIdList.forEach(studentId -> {
                        // 获取已经添加过的做题数据Exercise
                        List<LabExercise> exerciseList = BeanProvider.labExerciseService.findBySCV(studentId, relation.getClassId(), relation.getSchemeId());
                        // 利用stream api , 获取已经添加过的题目的pid
                        Set<Long> pidSet = exerciseList.stream().map(LabExercise::getQuestionId).collect(Collectors.toSet());
                        // 遍历添加做题数据前 , 过滤已经添加过的题目pid , 避免无用的添加(减少数据库IO)
                        labQuestionList.stream().filter(question -> !pidSet.contains(question.getId())).forEach(q -> {
                            exercise.setSchemeId(relation.getSchemeId());
                            exercise.setStudentId(studentId);
                            exercise.setQuestionId(q.getId());
                            exercise.setClassId(relation.getClassId());
                            // exerciseService 底层sql用的是insert ignore , 就不怕插入出错了
                            BeanProvider.labExerciseService.insertWithNotCheck(exercise);
                            // 每个实验题都有若干个附带的练习题，在此初始化
                            List<PracticeQuestion> pqs = BeanProvider.practiceQuestionService.findByLabQuestionId(q.getId());
                            pqs.forEach(pq -> {
                                if (pqe.isSelect(pq.getType())) {
                                    pqe.setExerciseContent(PracticeEnum.EMPTY_OPTION_CONTENT);
                                } else {
                                    // 填空题初始化
                                    pqe.setExerciseContent(PracticeEnum.EMPTY_EXERCISE_CONTENT);
                                }
                                pqe.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
                                pqe.setPracticeQuestionId(pq.getId());
                                pqe.setSubmitTime(null);
                                pqe.setScore(0);
                                pqe.setStudentId(studentId);
                                // TODO: 性能比较
                                // 1. 每次插入都是同一个PracticeExercise，频繁创建连接
                                // 2. 频繁new PracticeExercise，每一个实验题插入一次（pqe列表）

                                // 底层需要使用insert ignore into, 防止插入出错
                                BeanProvider.practiceExerciseService.insertExercise(pqe);
                            });
                        });

                    });
                });
            }

        });
    }
}
