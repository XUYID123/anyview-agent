package com.anyview.dao;

import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 练习题库和学校的联表
 * @author fzw
 * @date 2021-11-29 22:01
 */

public interface PracticeQuestionAndSchoolDao {


    /**
     * 删除一个练习题-学校关系
     * @param practiceQuestionId:
     * @param schoolId:
     * @return :
     */
    int delete(@Param("practiceQuestionId") Long practiceQuestionId, @Param("schoolId") Long schoolId);


    /**
     * 根据练习题id删除与之相关的练习题库-学校关系
     * @param practiceQuestionId:
     * @return :
     */
    int deleteByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 添加一个练习题-学校关系
     * @param practiceQuestionId:
     * @param schoolId:
     * @return :
     */
    int insert(@Param("practiceQuestionId") Long practiceQuestionId, @Param("schoolId") Long schoolId);

    /**
     * 添加多个练习题-学校关系
     * @param practiceQuestionId :
     * @param schoolIds :
     * @return :
     */
    int inserts(@Param("practiceQuestionId") Long practiceQuestionId, @Param("schoolIds") List<Long> schoolIds);

    /**
     * 根据练习题id来获取对该练习题公开的学校名称
     * @param practiceQuestionId :
     * @return :
     */
    List<String> getNameByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 根据练习题id来获取该练习题公开的学校id
     * @param practiceQuestionId 练习题id
     * @return 公开学校id
     */
    List<Long> getIdByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId);
}
