package com.anyview.user.init;

import com.anyview.constants.PracticeEnum;
import com.anyview.entity.*;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.service.CourseDesignScoreService;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author hjq
 * @date 2023/11/28 23:15
 */
public class SaveCourseExercise extends ExerciseInit {
    private List<Long> courseExerciseIdList;

    @Override
    public void run() {
        Date currentTime = new Date();
        // 按课程编排id分组
        Map<Long, List<CourseArrangeAndScheme>> listMap = list.stream().collect(Collectors.groupingBy(CourseArrangeAndScheme::getCourseArrangeId));
        // 遍历 按课程编排id分组 的map
        listMap.forEach((courseArrangeId, courseArrangeAndSchemes) -> {

            // "非历史学期"的课程编排要能够进行做题数据的添加(即不仅仅局限于"当前学期")
            if (!BeanProvider.courseArrangeService.find(courseArrangeId).isPastTerm()) {

                // 遍历"非历史学期"的课程编排的 "课程编排 - 作业表" 关系, 进行添加操作
                courseArrangeAndSchemes.forEach(relation -> {
                    // 根据作业表id找题目List(是作业表关联的有效的题目)
                    List<CourseDesignQuestion> courseDesignQuestionList = BeanProvider.questionService.findCourseDesignBySchemeId(relation.getSchemeId());
                    // 遍历添加学生的做题数据
                    studentIdList.forEach(studentId -> {
                        // 获取已经添加过的做题数据Exercise
                        List<CourseDesignExercise> exerciseList = BeanProvider.courseDesignExerciseService.findBySCV(studentId, relation.getClassId(), relation.getSchemeId());
                        // 利用stream api , 获取已经添加过的题目的pid
                        Set<Long> pidSet = exerciseList.stream().map(each -> Long.valueOf(each.getQuestionId())).collect(Collectors.toSet());
                        // 遍历添加做题数据前 , 过滤已经添加过的题目pid , 避免无用的添加(减少数据库IO)
                        courseDesignQuestionList.stream().filter(question -> !pidSet.contains(question.getId())).forEach(q -> {
                            CourseDesignExercise exercise = new CourseDesignExercise(studentId, relation.getClassId(), relation.getSchemeId(), q.getId(), 0f, currentTime, 0);
                            // exerciseService 底层sql用的是insert ignore , 就不怕插入出错了
                            BeanProvider.courseDesignExerciseService.insertWithNotCheck(exercise);
                        });

                    });
                });
            }

        });

        //初始化courseDesignScore,因为courseDesignScore和courseDesignExercise对应，
        //分开初始化可能会发生courseDesignScore初始化时courseDesignExercise未全部初始化
        //后面有其他方法再修改
        CourseDesignScoreService courseDesignScoreService = BeanProvider.courseDesignScoreService;
        studentIdList.forEach(studentId -> {
            //学生全部的courseDesignExercise
            courseExerciseIdList = BeanProvider.courseDesignExerciseService.findList("studentId", studentId)
                    .stream().map(CourseDesignExercise::getId).collect(Collectors.toList());
            //已经初始化的courseDesignScore
            Set<Long> existedExerciseIds = courseDesignScoreService.findByStudentId(studentId).stream()
                    .map(CourseDesignScore::getCourseDesignExerciseId).collect(Collectors.toSet());
            courseExerciseIdList.forEach(courseDesignExerciseId -> {
                //学生没有初始化的courseDesignScore
                if (!existedExerciseIds.contains(courseDesignExerciseId)) {
                    CourseDesignScore score = new CourseDesignScore();
                    score.init(courseDesignExerciseId, studentId);
                    courseDesignScoreService.insert(score);
                }
            });
        });
    }
}
