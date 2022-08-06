package com.anyview.exercise.service;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.SchemeClassDto;
import com.anyview.entity.LabExercise;
import com.anyview.exercise.dto.LabExerciseListDisplayDto;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-08-06 12:50
 **/
public interface LabExerciseService extends BaseService<Long, LabExercise> {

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
     * 指定教师、作业表、学期下，某些班级的全部学生的章节做题清空列表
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
    LabExerciseListDisplayDto getStudentDataList(Long teacherId, String term, Long courseId, Long schemeId, List<Long> classIds, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);
}
