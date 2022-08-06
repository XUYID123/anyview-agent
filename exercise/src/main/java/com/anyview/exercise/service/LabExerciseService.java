package com.anyview.exercise.service;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.SchemeClassDto;
import com.anyview.dto.SchemeDetailDto;
import com.anyview.dto.StuExerciseDetail;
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

    /**
     * 根据作业表id和课程编排id, 获取作业表的全部题目数据.
     * 数据包括教师的作业表下, 其相关班级学生的做题结果总结:
     * 已完成人数, 平均编译正确/错误次数, 平均运行正确/错误次数, 平均做题时长
     *
     * @param teacherId        教师id。null时为管理员调用
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param term             学期。"全部学期"：全部学期；其他：指定学期
     * @param search           模糊查询: 题目编号, 题目简介
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 题目数据总结列表
     */
    AnyviewPageInfo<SchemeDetailDto> problemDataListOfHomework(Long teacherId, Long courseId, Long schemeId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);


    /**
     * 指定课程安排和作业表下、获取指定学生的各题目情况
     *
     * @param schemeId         作业表id
     * @param classId          班级id
     * @param studentId        学id
     * @param search           模糊查询：章节，题目编号，题目简介
     * @param sortPropertyName 排序的关键字
     * @param sortRule         排序的规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 学生的题目情况
     */
    AnyviewPageInfo<StuExerciseDetail> problemDataListOfStudent(Long teacherId, String term, Long courseId, Long schemeId, Long classId, Long studentId, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

}
