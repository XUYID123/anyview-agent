package com.anyview.user.init;

import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.user.provider.BeanProvider;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author hjq
 * @date 2023/11/28 23:14
 */
public class SaveCodeExercise extends ExerciseInit {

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
