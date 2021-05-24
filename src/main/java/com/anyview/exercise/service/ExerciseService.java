package com.anyview.exercise.service;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.ExerciseDetail;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.entity.Teacher;
import com.anyview.service.BaseService;
import org.omg.CORBA.OBJ_ADAPTER;

import java.util.*;

public interface ExerciseService extends BaseService<Long, Exercise> {

    List<Exercise> simpleFindByVPC(Long vid,List<Long> problemIds,List<Long> classIds);

    List<Exercise> findByVPC(Long vid,Long pid,List<Long> classIds);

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
     * @param teacher 教师
     * @param vid 作业表id
     * @param cid 合班的班级id数组
     * @return Map结果集：所选班级的平均 卷面分、态度分、做题时长、通过题数，每个学生的数据集合，态度分比例
     */
    Map<String, Object> handleExercise(Teacher teacher, Long vid, Long[] cid);

    /**
     * 对做题数据的处理  --管理员
     * @param schemeId
     * @param cids 合班的班级id数组
     * @return Map结果集：所选班级的平均 卷面分、态度分、做题时长、通过题数，每个学生的数据集合，态度分比例
     */
    Map<String, Object> handleExercise(Long schemeId, Long[] cids);

    /**
     * 根据学校id和作业表获取作业表情况
     * @param paramMap <teacherId || schoolId>
     * @param pageNumber
     * @param pageSize
     * @return
     */
    ResultDto<?> getSchemeDetail(HashMap<String, Object> paramMap, Integer pageNumber, Integer pageSize);

    /**
     * 一道题目的完成情况、平均次数、做题时长
     *      分为 已完成学生、所有学生、
     * @param exercises 做题数据
     * @return Map<String, Object>
     */
    Map<String, Object> toCountExercises(List<Exercise> exercises);

    /**
     * 获取题目题目详情
     * @param param
     * @param pageNumber
     * @param pageSize
     * @return
     */
    AnyviewPageInfo<ExerciseDetail> getProblemDetail(Map<String, Object> param, Integer pageNumber, Integer pageSize);

    /**
     * 获取做题数据的各项平均值
     * @param param <schemeId>, [classIds数组]，[problemIds数组], [search]
     * @return
     */
    Map<String,Object> getAvgDateOrderByProblemId(Map<String, Object> param);

    /**
     * 根据班级id和题目id获取该班所有学生该题的答案
     * @param cId 班级id
     * @param pId 题目id
     * @return
     */
    List<Exercise> getExListByPC (Long cId, Long pId);

    /**
     * 获取单道题答案
     * @param pId 题目id
     * @param vId 作业表id
     * @param sId 学生id
     * @return
     */
    Exercise getExercise(Long pId, Long vId, Long sId);

    /**
     * 获取一道题所有学生的答案
     * @param pId 题目id
     * @return
     */
    List<Exercise> getExListByPId(Long pId);

    /**
     * 获取一道题的一个班级学生的答案
     * @param cId 班级id
     * @param vId 作业表id
     * @param pId 题目id
     * @return
     */
    List<Exercise> getExListByCVP(Long cId, Long vId, Long pId);
}
