package com.anyview.dao;

import com.anyview.entity.Practice;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 练习dao
 * @author fzw
 * @date 2021-11-13 20:53
 */
public interface PracticeDao extends BaseDao<Long, Practice> {

    /**
     * 用于插入时联系练习与班级
     * @param practiceId 练习id
     * @param classIds 班级id数组
     */
    void insertPracticeClass(@Param("practiceId") Long practiceId, @Param("classIds") List<Long> classIds);

    /**
     * 删除所有与某练习联系的班级，用于修改班级后重新插入
     * @param practiceId 练习id
     */
    void deleteAllPracticeClass(@Param("practiceId") Long practiceId);

    /**
     * 删除指定的练习联系
     * @param practiceId 练习id
     * @param classId    班级id
     */
    void deletePracticeClass(@Param("practiceId") Long practiceId, @Param("classId") Long classId);

    /**
     * 自增交卷人数
     * @param practiceId 练习id
     */
    void increSubmitNumber(@Param("practiceId") Long practiceId);

    /**
     * 查找该练习的题目数
     * 用于修改练习后再插入
     * @param practiceId 练习id
     * @return 该练习的题目数
     */
    Integer selectQuestionNumber(@Param("practiceId") Long practiceId);

    /**
     * 删除练习
     * @param params 删除练习
     * @return 删除成功 > 0
     */
    Long deletePractice(Map<String, ?> params);

    /**
     * 等值查询，搜索同名练习
     * @param params params
     * @return T
     */
    List<Practice> findByCheckNameSimilar(Map<String, ?> params);

    /**
     * 查找练习顺带查找出课程名
     * @param practiceId 练习id
     * @return 练习
     */
    Practice findWithCourseName(Long practiceId);

    /**
     * 查看练习关联的班级
     * @param practiceId 练习id
     * @return 练习关联的班级的id集合
     */
    List<Long> selectPracticeClasses(@Param("practiceId") Long practiceId);

    /**
     * 获取练习状态
     * @param practiceId 练习id
     * @return 练习状态
     */
    Integer findPracticeStatus(@Param("practiceId") Long practiceId);

    /**
     * 查询班级下所有练习
     * @param classId 班级id
     */
    List<Practice> selectPracticeByCId(@Param("classId") Long classId);
}
