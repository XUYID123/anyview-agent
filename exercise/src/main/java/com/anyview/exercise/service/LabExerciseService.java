package com.anyview.exercise.service;

import com.anyview.dto.*;
import com.anyview.entity.LabExercise;
import com.anyview.exercise.dto.*;
import com.anyview.service.BaseService;

import java.util.List;
import java.util.Map;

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
    AnyviewPageInfo<LabSchemeCorrectDisplayDto> getQuestionDataListForTeacher(Long teacherId, Long courseId, Long schemeId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);


    /**
     * 指定课程安排和作业表下、获取指定学生的各题目情况
     *
     * @param teacherId        教师id
     * @param term             学期 - 2020春
     * @param courseId         课程id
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
    AnyviewPageInfo<StuExerciseDetail> getQuestionDataListForStudent(Long teacherId, String term, Long courseId, Long schemeId, Long classId, Long studentId, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

    /**
     * 题目平均数据。包括只统计已通过的，全部两类
     *
     * @param teacherId 教师id
     * @param courseId  课程id
     * @param schemeId  作业表id
     * @param term      学期
     * @param problemId 题目id
     * @param classId   班级id
     * @return 平均数据的map集
     */
    Map<String, Object> problemDataAvg(Long teacherId, Long courseId, Long schemeId, String term, Long problemId, Long classId);


    /**
     * 指定学期、教师、作业表、题目、班级下学生的做题结果列表
     *
     * @param teacherId        教师id
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param problemId        题目id
     * @param classId          班级id
     * @param term             学期。null：全部学期；其他：指定学期
     * @param search           模糊查询：班级名，学生学号，学生姓名
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 做题结果列表
     */
    AnyviewPageInfo<LabExerciseDetail> getStudentDataListForQuestion(Long teacherId, Long courseId, Long schemeId, Long problemId, Long classId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

    /**
     * 获取练习题批改的相关上下文数据
     *
     * @param labQuestionId 实验题题目id
     * @param classId       班级id
     * @return 相关上下文数据
     */
    LabPracticeCorrectDisplayDto getLabPracticeCorrectInfo(Long labQuestionId, Long classId);

    /**
     * 获取指定学生的练习题批改数据
     *
     * @param userInfo      操作用户
     * @param schemeId      作业表id
     * @param studentId     学生id
     * @param labQuestionId 实验题题目id
     * @return 练习题批改数据
     */
    LabPracticeCorrectDto getLabPracticeCorrect(UserInfo userInfo, Long schemeId, Long studentId, Long labQuestionId);

    /**
     * 为单道练习题赋分
     *
     * @param user 操作
     * @param psd  赋分信息
     * @return 响应信息
     */
    ResultDto<?> updatePracticeScore(UserInfo user, PracticeScoreDto psd);

    /**
     * 作业表图形概况
     *
     * @param schemeId   作业表id
     * @param proportion 百分之几的学生完成
     * @return 有序的图形数组
     */
    List<VisualDto<Integer, Integer>> visualScheme(Long schemeId, List<Long> classIds, int proportion);
}
