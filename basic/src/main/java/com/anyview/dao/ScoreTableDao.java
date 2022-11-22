package com.anyview.dao;

import com.anyview.dto.StuScore;
import com.anyview.entity.ScoreTable;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author TT
 * <p>
 * 2017年8月22日
 */
public interface ScoreTableDao extends BaseDao<Long, ScoreTable>{

    String PARAM_ID = "id";

    String PARAM_SID = "sid";

    String PARAM_CID = "cid";

    String PARAM_VID = "vid";

    /**
     * 获取学生成绩列表
     * @param teacherId 教师id
     * @param term 学期
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param classId 班级id
     * @param search 模糊查询：班级、学号、姓名
     * @return StuScore列表
     */
    List<StuScore> findStuScoreListBySchemeCourseArrange(@Param("teacherId") Long teacherId,
                                                         @Param("term") String term,
                                                         @Param("courseId") Long courseId,
                                                         @Param("schemeId") Long schemeId,
                                                         @Param("classId") Long classId,
                                                         @Param("search") String search);

    /** TODO 暂用FirstPastTime代替ExerciseStatus来判断学生题目是否完成
     * 获取学生成绩列表(temp)
     * @param teacherId 教师id
     * @param term 学期
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param classId 班级id
     * @param search 模糊查询：班级、学号、姓名
     * @return StuScore列表
     */
    List<StuScore> tempFindStuScoreListBySchemeCourseArrange(@Param("teacherId") Long teacherId,
                                                         @Param("term") String term,
                                                         @Param("courseId") Long courseId,
                                                         @Param("schemeId") Long schemeId,
                                                         @Param("classId") Long classId,
                                                         @Param("search") String search);

    /**
     * 获取练习分比重
     * @param teacherId
     * @param term
     * @param courseId
     * @param schemeId
     * @param classId
     * @return
     */
    Integer getPracticeProportion(@Param("teacherId") Long teacherId, @Param("term") String term, @Param("courseId") Long courseId, @Param("schemeId") Long schemeId, @Param("classId") Long classId);

    /**
     * 获取过程分比重
     * @param teacherId
     * @param term
     * @param courseId
     * @param schemeId
     * @param classId
     * @return
     */
    Integer getProcessProportion(@Param("teacherId") Long teacherId, @Param("term") String term, @Param("courseId") Long courseId, @Param("schemeId") Long schemeId, @Param("classId") Long classId);

    /**
     * 更新某个班的练习分比重
     * @param schemeId
     * @param classId
     * @param proportion
     * @return
     */
    Long updatePracticeProportion(@Param("schemeId") Long schemeId, @Param("classId") Long classId, @Param("proportion") Integer proportion);

    /**
     * 更新做题数据的过程分比重
     * @param schemeId
     * @param classId
     * @param proportion
     * @return
     */
    Long updateProcessProportion(@Param("schemeId") Long schemeId, @Param("classId") Long classId, @Param("proportion") Integer proportion);

    /**
     * 更新编程分，并联动更新综合分
     * @param scoreId id
     * @param score 编程分
     * @return
     */
    Long updateProgramScore(@Param("scoreId") Long scoreId, @Param("score") Float score);

    /**
     * 更新练习分，并联动更新综合分
     * @param scoreId id
     * @param score 练习分
     * @return
     */
    Long updatePracticeScore(@Param("scoreId") Long scoreId, @Param("score") Float score);

    /**
     * 更新生成综合分
     * @param schemeId
     * @param classId
     * @return
     */
    Long scoreCount(@Param("schemeId") Long schemeId, @Param("classId") Long classId);

    /**
     * 将所有分数设置为0，将是否自动评分标志设为自动评分
     * @param schemeId
     * @param classId
     * @return
     */
    Long setAllScoreToZero(@Param("schemeId") Long schemeId, @Param("classId") Long classId);

    /**
     * 将自动评分的分数设置为0，将是否自动评分标志设为自动评分
     * @param schemeId
     * @param classId
     * @return
     */
    long setAutoProgramScoreToZero(@Param("schemeId") Long schemeId, @Param("classId") Long classId);

    /**
     * 将自动评分的分数设置为0，将是否自动评分标志设为自动评分
     * @param schemeId
     * @param classId
     * @return
     */
    long setAutoPracticeScoreToZero(@Param("schemeId") Long schemeId, @Param("classId") Long classId);

    /**
     * 修改编程分
     * @param schemeId 作业表id
     * @param classId 班级id
     * @param score 编程分
     * @return
     */
    long updateProgramScoreByStuSchemeClass(@Param("studentId") Long studentId, @Param("schemeId") Long schemeId, @Param("classId") Long classId, @Param("score") float score);

    /**
     * 将某作业表某班全部分数表的编程分设置成自动评分
     * @param schemeId
     * @param classId
     * @return
     */
    long setProgramToAuto(@Param("schemeId") Long schemeId, @Param("classId") Long classId);

    /**
     * 将某作业表某班全部分数表的练习分设置成自动评分
     * @param schemeId
     * @param classId
     * @return
     */
    long setPracticeToAuto(@Param("schemeId") Long schemeId, @Param("classId") Long classId);

    /**
     * 将指定分数表的编程分标识改为null
     * @param scoreId
     * @return
     */
    long updateManualProgramScoreToNull(@Param("scoreId") Long scoreId);

    /**
     * 将指定分数表的练习分标识改为null
     * @param scoreId
     * @return
     */
    long updateManualPracticeScoreToNull(@Param("scoreId") Long scoreId);

    /**
     * 更新编程分标志
     * @param id
     * @param sid
     * @param vid
     * @param cid
     * @param manual
     * @return
     */
    long updateManualProgramScore(Long id, Long sid, Long vid, Long cid, Integer manual);

    /**
     * 更新练习分标志
     * @param id
     * @param sid
     * @param vid
     * @param cid
     * @param manual
     * @return
     */
    long updateManualPracticeScore(Long id, Long sid, Long vid, Long cid, Integer manual);

    /**
     * 获取练习分占比
     * @param schemeId
     * @param classId
     * @return
     */
    Integer findPracticeProportion(Long schemeId, Long classId);

    /**
     * 获取过程分占比
     * @param schemeId
     * @param classId
     * @return
     */
    Integer findProcessProportion(Long schemeId, Long classId);
}
