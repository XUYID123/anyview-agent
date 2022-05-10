package com.anyview.dao;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 练习题和实验题dao
 * @author fzw
 * @date 2022-05-09 17:42
 */
public interface LabQuestionAndPracticeQuestionDao {

    /**
     * 删除一个实验题-练习题关系
     * @param lId : 实验题id
     * @param pId : 练习题id
     * @return :
     */
    int delete(@Param("labQuestionId") Long lId,
               @Param("practiceQuestionId") Long pId);

    /**
     * 根据实验题题id来删除关系
     * @param lId: 实验题id
     * @return : 删除的数量
     */
    int deleteByLabQuestionId(@Param("labQuestionId") Long lId);

    /**
     * 添加一个实验题-练习题关系
     * @param lId: 实验题id
     * @param pId: 练习题id
     * @return : 增加的数量
     */
    int insert(@Param("labQuestionId") Long lId, @Param("practiceQuestionId") Long pId);

    /**
     * 添加多个关系
     * @param lId: 实验题id
     * @param pIds: 多个练习题
     * @return : 增加数量
     */
    int insertList(@Param("labQuestionId") Long lId,@Param("practiceQuestionIds") List<Long> pIds);


    /**
     * 通过实验题id来获取该实验题关联练习集合id
     * @param lId 实验题id
     * @return 练习集合id
     */
    List<Long> getPracticeQuestionIdByLabQuestionId(@Param("labQuestionId") Long lId);

}
