package com.anyview.user.init;

import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Student;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.utils.ApplicationHelper;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author hjq
 * @date 2023/11/28 23:09
 */
public abstract class ExerciseInit implements Runnable{
    /** 课程编排 - 作业表关系 **/
    protected List<CourseArrangeAndScheme> list;

    /** 班级实体 关联的 学生的idList **/
    protected List<Long> studentIdList;

    @Override
    public void run() {

    }

    public void reloadOneStudentExercise(Long studentId){
        list = BeanProvider.courseArrangeAndSchemeService.findByStudentId(studentId);
        // list为非空 , 才从数据库中继续获取数据
        if(!list.isEmpty()){
            studentIdList = Collections.singletonList(studentId);
        }else{
            studentIdList = Collections.emptyList();
        }
        ApplicationHelper.SCHEDULED_THREAD_POOL.execute(this);
    }

    public void reloadOneClassExercise(Long classId){
        list = BeanProvider.courseArrangeAndSchemeService.findByClassId(classId);
        // list为非空 , 才从数据库中继续获取数据
        if(!list.isEmpty()){
            studentIdList = BeanProvider.studentService.findByClassId(classId)
                    .stream()
                    .map(Student::getId)
                    .collect(Collectors.toList());
        }else{
            studentIdList = Collections.emptyList();
        }
        ApplicationHelper.SCHEDULED_THREAD_POOL.execute(this);
    }
}
