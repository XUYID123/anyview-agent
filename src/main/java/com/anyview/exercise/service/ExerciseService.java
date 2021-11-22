package com.anyview.exercise.service;

import com.anyview.dto.*;
import com.anyview.entity.Exercise;
import com.anyview.entity.Teacher;
import com.anyview.exercise.bo.CommentBo;
import com.anyview.exercise.vo.SchemeCommentVo;
import com.anyview.service.BaseService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
     * 获取某班级某学生的作业表具有的教师批注
     *
     * @param cId  班级id
     * @param sId  学生id
     * @param vIds 作业表id集合
     * @return 返回List<SchemeCommentVo>
     */
    ResultDto<List<SchemeCommentVo>> listSchemeCommentNotRead(Integer cId, Integer sId, List<Integer> vIds);

    /**
     * 查询某班级某学生某作业表的某道题的教师批注
     *
     * @param eId 学生答案id
     * @return 返回这道题的教师批注
     */
    ResultDto<String> getCommentByEid(Long eId);

    List<Exercise> simpleFindByVPC(Long vid, List<Long> problemIds, List<Long> classIds);

    List<Exercise> findByVPC(Long vid, Long pid, List<Long> classIds);

    // xql: 根据作业表id和班级id查找
    List<Exercise> findByVidAndCid(Long vid, Long cid);

    List<Exercise> findBySVC(Long sid, Long vid, Long cid);

    List<Exercise> findByVP(Long vid, Long pid);

    // 合班时，合班的所有做题数据
    List<Exercise> findByVidAndCids(Long vid, List<Long> cids);

    // 图形展示时，多个班级多个题目的做题数据
    List<Exercise> findListByVPsCs(Long vid, List<Long> pids, List<Long> cids);

    /**
     * 对做题数据的处理
     *
     * @param teacher 教师
     * @param vid     作业表id
     * @param cid     合班的班级id数组
     * @return Map结果集：所选班级的平均 卷面分、态度分、做题时长、通过题数，每个学生的数据集合，态度分比例
     */
    Map<String, Object> handleExercise(Teacher teacher, Long vid, Long[] cid);

    /**
     * 对做题数据的处理  --管理员
     *
     * @param schemeId VID
     * @param cids     合班的班级id数组
     * @return Map结果集：所选班级的平均 卷面分、态度分、做题时长、通过题数，每个学生的数据集合，态度分比例
     */
    Map<String, Object> handleExercise(Long schemeId, Long[] cids);

    /**
     * 根据学校id和作业表获取作业表情况
     *
     * @param paramMap   <teacherId || schoolId>
     * @param pageNumber
     * @param pageSize
     * @return
     */
    ResultDto<?> getSchemeDetail(HashMap<String, Object> paramMap, Integer pageNumber, Integer pageSize);

    /**
     * 一道题目的完成情况、平均次数、做题时长
     * 分为 已完成学生、所有学生、
     *
     * @param exercises 做题数据
     * @return Map<String, Object>
     */
    Map<String, Object> toCountExercises(List<Exercise> exercises);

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
     * 获取题目题目详情
     *
     * @param param
     * @param pageNumber
     * @param pageSize
     * @return
     */
    AnyviewPageInfo<ExerciseDetail> getProblemDetail(Map<String, Object> param, Integer pageNumber, Integer pageSize);

    /**
     * 获取做题数据的各项平均值
     *
     * @param param <schemeId>, [classIds数组]，[problemIds数组], [search]
     * @return
     */
    Map<String, Object> getAvgDateOrderByProblemId(Map<String, Object> param);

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
}
