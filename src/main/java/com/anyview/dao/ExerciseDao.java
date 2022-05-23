package com.anyview.dao;

import com.anyview.dto.SchemeDetailDto;
import com.anyview.dto.StuExerciseDetail;
import com.anyview.entity.CodeBase;
import com.anyview.entity.Exercise;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 学生的做题数据dao
 * <p>
 * 一行exercise表示一个学生在某个班级做某道作业表的某道题目的做题数据
 * </p>
 */
public interface ExerciseDao extends BaseDao<Long, Exercise> {
    /**
     * 主键eid
     */
    String PARAM_EID = "eid";
    /**
     * 题目id
     */
    String PARAM_PID = "pid";
    /**
     * 作业表id
     */
    String PARAM_VID = "vid";
    /**
     * 学生id
     */
    String PARAM_SID = "sid";
    /**
     * 班级id
     */
    String PARAM_CID = "cid";
    /**
     * 模糊查询
     */
    String PARAM_SEARCH = "search";

    /**
     *
     * 根据作业表id和学生id统计该作业表新评语数量，即：
     * SELECT COUNT(EID) FROM `exercisetable` WHERE VID=vId AND commentStatus=0 AND SID=sId
     *
     * @param vId 作业表id
     * @param sId 学生id
     * @return 作业表新评语数量
     */
    Integer countNewCommentByVs(@Param("vId") Long vId,
                             @Param("sId") Long sId);

    /**
     * 查询某班级某学生某作业表有教师批注的数据
     *
     * @param cId           班级id
     * @param sId           学生id
     * @param vId           作业表id
     * @param commentStatus 教师批注状态
     * @return 返回List<Exercise>
     */
    List<Exercise> listExciseWithCommentByCsv(@Param("cId") Integer cId,
                                              @Param("sId") Integer sId,
                                              @Param("vId") Integer vId,
                                              @Param("commentStatus") Integer commentStatus);

    List<Exercise> simpleFindByVPC(Map<String, Object> map);

    List<Exercise> findByVPC(Map<String, Object> map);

    /**
     * 根据题目id或题库id查询测试数量
     *
     * @param questionId 题目id
     * @param bankId     题库id
     * @return
     */
    Integer countExercisesByQuestionIdOrBankId(@Param("questionId") Long questionId,
                                               @Param("bankId") Long bankId);

    void saveExercise(@Param("eid") String eId, @Param("eContent") String eContent, @Param("lastTime") String commitTime);

    void updateCmpTimesDao(@Param("eid") String eid, @Param("cmpCount") int cmpcount, @Param("cmpRightCount") int cmprightcount, @Param("cmpErrorCount") int cmperrorcount);

    Exercise getExerciseContent(Long eid);

    List<Exercise> getExercise(@Param("pid") Integer pid, @Param("vid") Integer vid, @Param("sid") Integer sid);

    Integer getStuExerciseCount(@Param("sid") Integer sid);

    /* add  */
    Exercise getExerciseByEid(Integer Eid);

    Exercise getExerciseByEidMaster(Integer Eid);

    int saveExercise1(Exercise exercise);

    void saveRandom(Exercise exercise);

    void savePastCode(Exercise exercise);

    void savePoints(Exercise exercise);

    void updateStatus(int sid);

    void saveExam(int eid);

    /**
     * 列表
     *
     * @param schemeId 作业表id
     * @param classIds 班级id集合
     * @param enabled  是否有效
     * @return
     */
    List<Exercise> findListBySchemeIdAndClassIds(@Param("schemeId") Long schemeId,
                                                 @Param("classIds") List<Long> classIds,
                                                 @Param("enabled") boolean enabled);

    List<Exercise> findListByVPsCs(@Param("vid") Long vid, @Param("pids") List<Long> pids, @Param("cids") List<Long> cids);

    /**
     * 获取某个作业表下通过题目的数量
     *
     * @param schemeId
     * @param studentId
     * @param classId
     * @return
     */
    Integer countPassExerciseNum(@Param("schemeId") Long schemeId, @Param("studentId") Long studentId, @Param("classId") Long classId);

    /**
     * 获取平均值，通过作业表id和班级id，可模糊查询
     *
     * @param param <schemeId>, [classIds数组]，[problemIds数组], [search]
     * @return
     */
    List<SchemeDetailDto> getAvgDateOrderByProblemId(Map<String, Object> param);

    /**
     * 统计指定作业表、班级下的已完成题数
     *
     * @param schemeId
     * @param classId
     * @return
     */
    int countPassBySchemeIdAndClassId(@Param("schemeId") Long schemeId, @Param("classId") Long classId);

    /**
     * 获取带有题目信息的做题数据
     *
     * @param param 可选：sid, cid, vid, pid, eid, search(题目章节、编号、简介)
     * @return
     */
    List<StuExerciseDetail> findProExercises(Map<String, Object> param);

    /**
     * 只获取Exercise相关字段
     *
     * @param teacherId
     * @param term
     * @param courseId
     * @param schemeId
     * @param problemId
     * @param classId
     * @param studentId
     * @return
     */
    List<Exercise> simpleFindList(@Param("teacherId") Long teacherId, @Param("term") String term, @Param("courseId") Long courseId, @Param("schemeId") Long schemeId, @Param("problemId") Long problemId, @Param("classId") Long classId, @Param("studentId") Long studentId);

    /**
     * 根据EID查找部分数据，用于更新做题时长
     * @param eid eid
     * @return the exercise
     */
    Exercise findForChangeTime(@Param("eid") Long eid);

    /**
     * 更新做题时长
     * @param exercise updated exercise
     */
    void updateExerciseTime(Exercise exercise);


    /**
     * 获取对应题目的exercise的eid以及firstPastCode
     * @param pid
     * @return
     */




    List<Exercise> getAllByPidMaster(@Param("pid") Integer pid);

    List<Exercise> getAllByPid( @Param("pid") Integer pid);


    List<Exercise> getAllByPid2( @Param("pid") Integer pid);





    /**
     * 获取exercise的所有pid
     * @return
     */
    List<Integer>getAllPid();




    List<Integer>getAllPidMaster();
    /**修改最高相似度
     *
     * @param eid  exercise的主键
     */
    void updateTheMostSimilarity(@Param("eid") Long eid,@Param("mostSimilarity") Long mostSimilarity);



    void updateTheMostSimilarityMaster(@Param("eid") Long eid,@Param("mostSimilarity") Long mostSimilarity);


    /**
     * 获取所有exercise的最高相似度
     * @return
     */
    List<Exercise> getAllEid();



    List<Exercise> getAll(@Param("pid") Integer pid);


    List<Exercise> geta();



    /**
     * 获取所有的exercise的eid,pid,maximum_similarity;
     * @return
     */
    List<Exercise> getAllExercises();

    List<Exercise> getAllExerciseMaster();




}
