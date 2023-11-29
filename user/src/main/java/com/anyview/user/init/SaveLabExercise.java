package com.anyview.user.init;

import com.anyview.constants.PracticeEnum;
import com.anyview.entity.*;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.utils.ApplicationHelper;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author hjq
 * @date 2023/11/28 23:15
 */
public class SaveLabExercise extends ExerciseInit{
    @Override
    public void run() {
        Date currentTime = new Date();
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
                            LabExercise exercise = new LabExercise(studentId, relation.getClassId(), relation.getSchemeId(), q.getId(), 0f, currentTime, 0);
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
