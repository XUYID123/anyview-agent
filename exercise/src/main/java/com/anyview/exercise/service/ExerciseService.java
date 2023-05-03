package com.anyview.exercise.service;

import com.anyview.dto.*;
import com.anyview.entity.Exercise;
import com.anyview.entity.Teacher;
import com.anyview.exercise.dto.VisualDto;
import com.anyview.exercise.bo.CommentBo;
import com.anyview.exercise.dto.visual.QueRecentHotDetailDto;
import com.anyview.exercise.dto.visual.StuRecentHotDetailDto;
import com.anyview.service.BaseService;
import com.github.pagehelper.PageInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ExerciseService extends BaseService<Long, Exercise> {
    /**
     * 修改某条作业答案的批注状态为已读
     *
     * @param eId 作业答案id
     * @return 返回修改结果
     */
    ResultDto<?> updateCommentStatus(Long eId);

    /**
     * 给某道题的答案添加批注
     *
     * @param commentBo 添加批注信息的封装类
     * @return 返回提示信息
     */
    ResultDto<?> saveComment(CommentBo commentBo);

    /**
     * 一道题目的完成情况、平均次数、做题时长
     * 分为 已完成学生、所有学生、
     *
     * @param exercises 做题数据
     * @return Map<String, Object>
     */
    Map<String, Object> toCountExercises(List<Exercise> exercises);

    /**
     * 根据班级id和题目id获取该班所有学生该题的答案
     *
     * @param cId 班级id
     * @param pId 题目id
     * @return
     */
    List<Exercise> getExListByPC(Long cId, Long pId);

    /**
     * 获取单道题答案
     *
     * @param pId 题目id
     * @param vId 作业表id
     * @param sId 学生id
     * @return
     */
    Exercise getExercise(Long pId, Long vId, Long sId);

    /**
     * 获取一道题所有学生的答案
     *
     * @param pId 题目id
     * @return
     */
    List<Exercise> getExListByPId(Long pId);

    /**
     * 获取一道题的一个班级学生的答案
     *
     * @param cId 班级id
     * @param vId 作业表id
     * @param pId 题目id
     * @return
     */
    List<Exercise> getExListByCVP(Long cId, Long vId, Long pId);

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
    AnyviewPageInfo<ExerciseDetail> studentDataListOfProblem(Long teacherId, Long courseId, Long schemeId, Long problemId, Long classId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

    /**
     * 指定教师、作业表下，相关班级的每个章节数据总结列表
     *
     * @param teacherId        教师id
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
    AnyviewPageInfo<SchemeClassDto> classDataListOfHomework(Long teacherId, Long courseId, Long schemeId, String term, Integer proportion, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

    /**
     * 获取多个班级平均数据
     *
     * @param teacherId   教师id
     * @param schemeId    作业表id
     * @param classIdList 班级id列表
     * @return 平均质量分、平均过程分、平均在线时长、平均完成题数
     */
    Map<String, Object> classDataAvg(Long teacherId, String term, Long courseId, Long schemeId, List<Long> classIdList);

    /**
     * 指定教师、作业表、学期下，某些班级的全部学生的章节做题清空列表
     *
     * @param schemeId         作业表id
     * @param classIds         班级id列表
     * @param search           模糊查询：班级名、学生学号、学生姓名
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 学生章节数据列表
     */
    AnyviewPageInfo<StuScore> studentDataListOfHomework(Long teacherId, String term, Long courseId, Long schemeId, List<Long> classIds, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

    /**
     * 学生
     * 获取作业表做题数据
     *
     * @param stuId
     * @param classId
     * @param schemeId
     * @param search
     * @param sortPropertyName
     * @param sortRule
     * @param pageNumber
     * @param pageSize
     * @return
     */
    AnyviewPageInfo<StuExerciseDetail> proExeListByStu(Long stuId, Long classId, Long schemeId, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

    /**
     * 指定班级、作业表下，指定题目的全班/通过的学生的平均统计
     * 包括：平均编译正确/错误次数，平均运行正确/错误次数，平均做题时长
     *
     * @param classId
     * @param schemeId
     * @param proId    题目id
     * @return 暂时用SchemeDetailDto返回
     */
    SchemeDetailDto proExerciseAvg(Long classId, Long schemeId, Long proId);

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

    /**
     * 修改分数
     *
     * @param eid
     * @param score
     * @param type  1过程分；2质量分
     * @return
     */
    long updateScore(Long eid, Float score, Integer type);

    /**
     * 单个班级，全部题目/某题目做题数据自动评分并异步更新
     * 如果长期未更新，那么耗时巨大，需要几分钟，所以进行异步操作
     *
     * @param exercises
     * @param schemeId
     * @param classId
     */
    void autoScoreAsyncUpdate(List<Exercise> exercises, Long schemeId, Long classId);

    /**
     * 单个班级，全部题目/某题目做题数据自动评分并更新
     *
     * @param exercises
     * @param schemeId
     * @param classId
     */
    void autoScoreUpdate(List<Exercise> exercises, Long schemeId, Long classId);

    /**
     * 设置某作业帮全班的做题数据为自动评分，包括质量分、过程分
     *
     * @param schemeId
     * @param classId
     * @return
     */
    boolean setToAuto(Long schemeId, Long classId);

    /**
     * 作业表图形概况
     *
     * @param schemeId   作业表id
     * @param proportion 百分之几的学生完成
     * @return 有序的图形数组
     */
    List<VisualDto<Integer, Integer>> visualScheme(Long schemeId, List<Long> classIds, int proportion);

    List<VisualDto<Long, Integer>> visualSchemeChapter(Long schemeId, List<Long> classIds, Integer chapter);

    /**
     * 学生图形
     * TODO 可能需要拆成多个方法
     *
     * @param schemeId
     * @param classId
     * @param studentId
     * @return
     */
    Map<String, Object> visualStuDetail(Long schemeId, Long classId, Long studentId);

    /**
     * 学生章节图形
     * TODO 可能需要拆成多个方法
     *
     * @param schemeId
     * @param classId
     * @param studentId
     * @param chapter
     * @return
     */
    Map<String, Object> visualStuChapter(Long schemeId, Long classId, Long studentId, Integer chapter);

    /**
     * 获取学生近期热点
     * @param teacherId 教师id
     * @param classIds 班级id
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    StuRecentHotDetailDto stuRecentDetail(Long teacherId, List<Long> classIds, Long courseId, Long schemeId, Long startTime, Long endTime);

    /**
     * 获取题目近期热点
     * @param teacherId 教师id
     * @param classIds 班级id
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    QueRecentHotDetailDto queRecentDetail(Long teacherId, List<Long> classIds, Long courseId, Long schemeId, Long startTime, Long endTime);

    /**
     * 从redis中获取学生操作
     * @param classIds 班级id
     * @param schemeId 作业表id
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param operationType 操作类型 run/debug/compile
     * @return
     */
    Set<Object> getStuOperation(List<Long> classIds, Long schemeId, Long startTime, Long endTime, String operationType);
}
