package com.anyview.dao;

import com.anyview.entity.CodeContent;
import com.anyview.entity.CourseDesignCodeContent;
import org.apache.ibatis.annotations.Param;
import org.apache.xmlbeans.impl.xb.ltgfmt.Code;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-05-13 19:15
 **/
public interface CodeContentDao  extends BaseDao<Long, CodeContent>{

    /**
     * 插入代码
     * @param codeContent 代码信息
     * @return 插入行数
     */
    @Override
    Long insert(CodeContent codeContent);

    /**
     * 删除代码信息
     * @param codeContentId codeContentId
     * @return 删除行数
     */
    @Override
    Long delete(Long codeContentId);

    /**
     * 删除作业数据中的所有代码信息
     * @param labExerciseId 作业数据id
     * @return 删除行数
     */
    Long deleteAllLabExerciseCode(Long labExerciseId);

    /**
     * 查询作业数据中所有的代码信息
     * @param labExerciseId 作业数据id
     * @return 代码信息
     */
    List<CodeContent> queryAllCodeContentByLabExerciseId(Long labExerciseId);

    /**
     * 查询作业数据中所有的代码信息
     * @param courseDesignExerciseId 作业数据id
     * @return 代码信息
     */
    List<CourseDesignCodeContent> queryAllCodeContentByCourseDesignExerciseId(@Param("courseDesignExerciseId") Long courseDesignExerciseId);
}
