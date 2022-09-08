package com.anyview.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 实验题和学校关联的dao
 * @author fzw
 * @date 2022-05-09 17:43
 */
public interface LabQuestionAndSchoolDao {

    /**
     * 删除一个实验题-学校关系
     * @param lId: 实验题id
     * @param schoolId:
     * @return :
     */
    int delete(@Param("labQuestionId") Long lId, @Param("schoolId") Long schoolId);


    /**
     * 根据实验题id删除与之相关的实验题库-学校关系
     * @param lId: 实验题id
     * @return : 删除数目
     */
    int deleteByLabQuestionId(@Param("labQuestionId") Long lId);

    /**
     * 添加一个实验题-学校关系
     * @param lId: 实验题id
     * @param schoolId: 学校id
     * @return : 增加数量
     */
    int insert(@Param("labQuestionId") Long lId, @Param("schoolId") Long schoolId);

    /**
     * 添加多个实验题-学校关系
     * @param lId : 实验题id
     * @param schoolIds : 多个学校id
     * @return : 增加数量
     */
    int inserts(@Param("labQuestionId") Long lId, @Param("schoolIds") List<Long> schoolIds);

    /**
     * 根据实验题id来获取对该实验题公开的学校名称
     * @param labQuestionId :
     * @return :
     */
    List<String> getNameByLabQuestionId(@Param("labQuestionId") Long labQuestionId);

    /**
     * 根据实验题id来获取该实验题公开的学校id
     * @param lId 实验题id
     * @return 公开学校id
     */
    List<Long> getIdByLabQuestionId(@Param("labQuestionId") Long lId);


}
