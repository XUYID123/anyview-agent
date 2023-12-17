package com.anyview.exercise.service;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.SchemeClassDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.CourseDesignExercise;
import com.anyview.entity.CourseDesignQuestion;
import com.anyview.entity.CourseDesignScore;
import com.anyview.exercise.dto.CorrectStuCourseDesignDto;
import com.anyview.exercise.dto.CourseDesignListDisplayDto;
import com.anyview.exercise.dto.CourseDesignScoreDto;
import com.anyview.exercise.dto.LabExerciseListDisplayDto;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author ou`zi`ming
 * @date 2023年11月22日17时
 * discription
 */
public interface CourseDesignService extends BaseService<Long, CourseDesignExercise> {
    /**
     * 指定教师、作业表下，相关班级的每个章节数据总结列表
     *
     * @param teacherId        教师id
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param term             学期. null: 全部学期, 其他: 指定学期
     * @param proportion       百分之proportion的学生已完成题数
     * @param search           模糊查询：班级名
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 班级数据总结列表
     */
    AnyviewPageInfo<SchemeClassDto> getClassDataList(Long teacherId, Long courseId, Long schemeId, String term, Integer proportion, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

    /**
     * 指定教师、作业表、学期下，某些班级的全部学生的章节做题情况列表
     *
     * @param teacherId        教师id
     * @param term             学期id
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param classIds         班级id列表
     * @param search           模糊查询：班级名、学生学号、学生姓名
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 学生章节数据列表
     */
    CourseDesignListDisplayDto getStudentDataList(Long teacherId, String term, Long courseId, Long schemeId, List<Long> classIds, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

    /**
     * 获取指定学生课程设计题批改数据
     * @param schemeId 作业表id
     * @param studentId 学生id
     * @param courseDesignQuestionId 课程设计题id
     * @return 学生课程设计题批改数据
     */
    CorrectStuCourseDesignDto getCourseDesignCorrect(Long schemeId, Long studentId, Long courseDesignQuestionId);


    /**
     * 为课程设计题赋分
     * @param user 操作者
     * @param courseDesignScore 课程设计题数据
     * @return 响应信息
     */
    ResultDto<?> updateCourseDesignScore(UserInfo user, CourseDesignScoreDto courseDesignScore);
}
