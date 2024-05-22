package com.anyview.dao;

import com.anyview.entity.CourseDesignCodeContent;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author 王子晴
 * @create 2023-10-16-16:45
 */
public interface CourseDesignCodeContentDao  extends BaseDao<Long, CourseDesignCodeContent>{

    /**
     * 添加
     * @param courseDesignCodeContent 课设题内容
     * @return 添加数目
     */
    Integer insertCourseDesignCodeContent(CourseDesignCodeContent courseDesignCodeContent);

    /**
     * 根据id删除
     * @param courseDesignCodeContentId 课设题内容id
     * @return 删除数目
     */
    Integer deleteByCourseDesignCodeContentId(@Param("id") Long courseDesignCodeContentId);

    /**
     * 根据eid删除
     * @param courseDesignExerciseId eid
     * @return
     */
    Integer deleteAllCourseDesignCodeContentByExerciseId(@Param("eid") Long courseDesignExerciseId);

    /**
     * 根据id修改课设题内容
     * codeContentId: !null
     * @param courseDesignCodeContent 课设题内容
     * @return 修改数目
     */
    Integer updateCourseDesignCodeContent(CourseDesignCodeContent courseDesignCodeContent);

    /**
     * 根据eid查询所有数据
     * @param eid courseDesignExerciseId 课设练习题id
     * @return 课设题内容
     */
    List<CourseDesignCodeContent> queryAllCourseDesignExerciseByCourseDesignExerciseId(@Param("eid")Long eid);

    /**
     * 根据eid和文件名查询所有数据
     * @param eid courseDesignExerciseId 课设练习题id
     * @return 课设题内容
     */
    CourseDesignCodeContent queryCourseDesignExerciseByCourseDesignExerciseIdAndPath(@Param("eid")Long eid,@Param("path")String path);

}
