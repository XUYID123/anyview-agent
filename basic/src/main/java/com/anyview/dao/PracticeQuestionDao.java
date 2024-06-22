package com.anyview.dao;


import com.anyview.entity.PracticeQuestion;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

/**
 * 练习题dao
 * @author fzw
 * @date 2021-11-01 19:27
 */

public interface PracticeQuestionDao extends BaseDao<Long, PracticeQuestion> {

    /**
     * 根据题库id获取题目的基本信息
     * @param bankId 题库id
     * @return
     */
    List<PracticeQuestion> findSimplePracticeQuestionByBankId(Long bankId);

    /**
     * 练习题库id来获取该练习题库下的练习题id
     * @param bankId :
     * @return :
     */
    List<Long> findIdByQuestionBankId(@Param("bankId") Long bankId);

    /**
     * 根据练习题id获取题库id
     * @param id 练习题id
     * @return 题库id
     */
    Long findBankId(@Param("id") Long id);

    /**
     * 获取简单的练习题
     * @param params :
     * @return :
     */
    List<PracticeQuestion> findSimplePracticeQuestionByPage(Map<String, Object> params);

    /**
     * 模糊搜索名称
     * @param name :
     * @return 所有匹配名称
     */
    List<String> findNames(String name);

    /**
     * 根据章节和题库来获取所有该章节下的练习题的number
     * @param chapter:
     * @param bankId :
     * @return :
     */
    List<String> findNameByChapterAndQuestionBankId(@Param("chapter") Integer chapter, @Param("bankId") Long bankId);

    /**
     * 更新练习题编号
     * @param name 练习题编号
     * @param id：练习题id
     * @return ：
     */
    Integer updateName(@Param("name") String name, @Param("id") Long id);

    /**
     * 根据练习题id获取该练习题类型
     * @param practiceQuestionId 练习题id
     * @return 练习题类型
     */
    Integer findType(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 根据exerciseId查找相应的练习题题目
     * @param exerciseId 练习题答案id
     * @return 练习题题目
     */
    PracticeQuestion findByExerciseId(@Param("exerciseId") Long exerciseId);

    /**
     * 设置练习题为一道不属于该题库的空练习题
     * @param practiceQuestionId 练习题id
     */
    Integer setBankIdNull(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 获取通过练习题id获取练习题名称
     * @param practiceQuestionId practiceQuestionId
     * @return 练习题名称
     */
    String findNameById(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 根据多个练习题名称和实验题id获取该实验题中这些练习题名称对应id
     * @param practiceQuestionNames 练习题名称
     * @param labQuestionId 实验题id
     * @return  练习题id
     */
    List<Long> findIdsByNamesAndLabQuestionId(@Param("practiceQuestionNames") List<String> practiceQuestionNames, @Param("labQuestionId") Long labQuestionId);

    /**
     * 获取创建者信息，通过练习题id
     * @param practiceQuestionId :
     * @return :
     */
    PracticeQuestion findCreateDataById(@Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 根据实验题id查找实验练习题列表
     * @param labQuestionId 实验题id
     * @return 实验练习题列表
     */
    List<PracticeQuestion> findByLabLqId(@Param("labQuestionId") Long labQuestionId);

    /**
     * 获取scheme中实验题的练习题列表，展示截至时间。
     * @param labQuestionId : 实验题id
     * @return 实验练习题列表
     */
    List<PracticeQuestion> findSimplePracticeQuestionByLabQuestionId(@Param("labQuestionId") Long labQuestionId);

    /**
     * 根据实验题id获取关联的练习题number
     * @param labQuestionId 实验题id
     * @return 练习题number
     */
    List<String> findNamesByLabQuestionId(@Param("labQuestionId") Long labQuestionId);

    /**
     * 删除多个练习题
     * @param practiceQuestionIds 多个练习题id
     * @return 删除个数
     */
    int deletes(@Param("practiceQuestionIds") List<Long> practiceQuestionIds);

    /**
     * 根据练习题名称和实验题id获取该实验题中练习题名称对应id
     * @param name name
     * @param labQuestionId labQuestionId
     * @return :
     */
    Long findIdByNameAndLabQuestionId(@Param("name") String name, @Param("labQuestionId") Long labQuestionId);

    /**
     * 通过主键查询多个练习题
     * @param practiceId 多个练习题id
     * @return 删除个数
     */
    List<PracticeQuestion> findByPracticeId(@Param("practiceId") Long practiceId);

    void updateSameQuestionStem(@Param("oldQuestionStem")String oldQuestionStem ,  @Param("newQuestionStem")String newQuestionStem );


}
