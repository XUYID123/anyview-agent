package com.anyview.dao;

import com.anyview.entity.Practice;
import com.anyview.entity.PracticeQuestionExercise;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 学生练习dao
 *
 * @author Makonike
 * @date 2021-11-21 11:26
 **/
public interface PracticeExerciseDao extends BaseDao<Long, Practice> {

    /**
     * 查找学生某个练习的答案
     *
     * @param practiceId 练习id
     * @param studentId  学生id
     * @return 某个练习的答案
     */
    List<PracticeQuestionExercise> selectList(@Param("practiceId") Long practiceId, @Param("studentId") Long studentId);

    /**
     * 批量插入学生答案数据
     *
     * @param practiceQuestionExercises 学生答案数据集合
     * @return 修改条数
     */
    Long insertExercises(@Param("practiceQuestionExercises") List<PracticeQuestionExercise> practiceQuestionExercises);

    /**
     * 插入一条答案数据
     * 适用于实验题
     *
     * @param pqe 练习题答案
     * @return 修改条数
     */
    Long insertExercise(@Param("pqe") PracticeQuestionExercise pqe);


    /**
     * 删除某个练习的指定学生的所有答案
     * 用于再次提交时，直接覆盖原有答案
     *
     * @param practiceId 练习Id
     * @param studentId  学生id
     * @return 修改条数
     */
    Long deleteAllExercise(@Param("practiceId") Long practiceId, @Param("studentId") Long studentId);

    /**
     * 删除某个实验题中提交的某道练习的数据
     * 用于再次提交时，直接覆盖原有答案
     *
     * @param pqId 练习题id
     * @param sId  学生id
     * @return 修改条数
     */
    Long deleteLabPracticeExercise(@Param("practiceQuestionId") Long pqId, @Param("studentId") Long sId);

    /**
     * 更新批改结果
     *
     * @param practiceQuestionExercise 学生某题的答案
     * @return 修改条数
     */
    boolean updateEvaluateResult(PracticeQuestionExercise practiceQuestionExercise);

    /**
     * 根据学生id和练习题内容id查找学生练习题答案
     *
     * @param studentId         学生id
     * @param practiceContentId 练习题内容id
     * @return 练习题答案
     */
    PracticeQuestionExercise findByStudentIdAndPracticeContentId(@Param("studentId") Long studentId,
                                                                 @Param("practiceContentId") Long practiceContentId);

    /**
     * 根据学生id和练习题id查找练习答案
     *
     * @param studentId          学生id
     * @param practiceQuestionId 练习题id
     * @return 练习答案
     */
    PracticeQuestionExercise findByStudentIdAndPracticeQuestionId(@Param("studentId") Long studentId,
                                                                  @Param("practiceQuestionId") Long practiceQuestionId);

    /**
     * 根据班级id和实验题id查找练习答案
     * @param classId   班级id
     * @param labQuestionId 实验题题目id
     * @return 练习答案集合
     */
    List<PracticeQuestionExercise> findByClassIdAndLabQuestionId(@Param("classId") Long classId,
                                                           @Param("labQuestionId") Long labQuestionId);

    /**
     * 根据学生id和练习题id查找练习答案
     *
     * @param studentId          学生id
     * @param practiceQuestionId 练习题id
     * @return 练习答案
     */
    PracticeQuestionExercise simpleFindByStudentIdAndPracticeQuestionId(@Param("studentId") Long studentId,
                                                                        @Param("practiceQuestionId") Long practiceQuestionId);


    /**
     * 删除某个题目联系的所有答案
     *
     * @param practiceContentId 作业内容id
     */
    void deleteByPracticeContentId(@Param("practiceContentId") Long practiceContentId);

    /**
     * 删除某个班级联系的所有答案
     *
     * @param practiceContentId 练习内容id
     * @param classId           班级id
     */
    void deleteByPracticeClassId(@Param("practiceContentId") Long practiceContentId, @Param("classId") Long classId);

    /**
     * 根据练习内容id获取所有学生该练习的答案
     *
     * @param practiceContentId 练习内容id
     * @return 学生答案
     */
    List<PracticeQuestionExercise> findByPracticeContentId(Long practiceContentId);


    /**
     * 初始化练习内容的答案为某一个值
     *
     * @param practiceContentId 练习内容id
     * @param exerciseContent   学生答案
     * @return 更新数目
     */
    Long updateExerciseByPracticeContentId(@Param("practiceContentId") Long practiceContentId, @Param("exerciseContent") String exerciseContent);

    /**
     * 初始化某个练习题关联的所有的做题数据
     *
     * @param practiceQuestionId 练习题id
     * @param exerciseContent    学生答案
     * @return 更新数目
     */
    Long updateExerciseByPracticeQuestionId(@Param("practiceQuestionId") Long practiceQuestionId, @Param("exerciseContent") String exerciseContent);

    /**
     * TODO: 优化
     * 根据练习答案id查找该练习题的类型
     * NOTE: 其实是为了兼容以前pqe没有pqId
     *
     * @param exerciseId 练习题id
     * @return 练习题类型
     */
    Integer findTypeByExerciseId(@Param("exerciseId") Long exerciseId);

    /**
     * 根据题目类型，练习和学生id查询练习答案id集合
     *
     * @param type       特定题目类型
     * @param practiceId 练习id
     * @param studentId  学生id
     * @return 解答题id集合
     */
    List<Long> findExerciseIdForTypeForPracticeIdForStudentId(@Param("type") Integer type, @Param("practiceId") Long practiceId, @Param("studentId") Long studentId);

    /**
     * 根据题目类型，练习和学生id查询练习答案id集合
     *
     * @param type       特定题目类型
     * @param practiceId 练习id
     * @param studentId  学生id
     * @return 解答题id集合
     */
    List<PracticeQuestionExercise> findForTypeForPracticeIdForStudentId(@Param("type") Integer type, @Param("practiceId") Long practiceId, @Param("studentId") Long studentId);

    /**
     * 根据主键获取exercise
     *
     * @param exerciseId 练习答案id
     * @return 练习答案
     */
    PracticeQuestionExercise findExerciseById(@Param("exerciseId") Long exerciseId);

    /**
     * 根据内容和学生id查找练习答案
     *
     * @param contentId 练习内容id
     * @param studentId 学生id
     * @return 练习答案
     */
    PracticeQuestionExercise findTypeForContentIdAndStudentId(@Param("contentId") Long contentId, @Param("studentId") Long studentId);

    /**
     * 修改练习答案内容
     *
     * @param practiceExercise 练习答案
     * @return 更改次数
     */
    Long updatePracticeExercise(PracticeQuestionExercise practiceExercise);

    /**
     * 通过id获取单道练习题答案
     *
     * @param practiceExerciseId 练习题答案id
     * @return 练习题答案
     */
    PracticeQuestionExercise findPracticeQuestionExerciseById(@Param("practiceExerciseId") Long practiceExerciseId);

    /**
     * 根据多个练习题id删除学生做题信息
     *
     * @param practiceQuestionIds 练习题id
     * @return 删除的数目
     */
    Long deleteByPracticeQuestionIds(@Param("practiceQuestionIds") List<Long> practiceQuestionIds);

    /**
     * 查找该练习题对应的所有练习题答案
     *
     * @param practiceQuestionId 练习题id
     * @return 练习题答案集合
     */
    Integer countFinishNumByPracticeQuestionId(Long practiceQuestionId);

    /**
     * 根据练习id和班级id查询该班级下所有做题数据
     * @param practiceId 练习id
     * @param classId 班级id
     */
    List<PracticeQuestionExercise> selectListByCId(@Param("practiceId") Long practiceId, @Param("classId") Long classId);
}
