package com.anyview.dao;

import com.anyview.entity.FileCourseDesignExercise;
import com.anyview.entity.FileStoreInformation;
import org.apache.ibatis.annotations.Param;

/**
 * @author hxj
 * @date 2023-11-15
 **/
public interface FileCourseDesignExerciseDao {


    /**
     * 插入练习题和文件的关系，便于能够找到学生上传的文件
     */
    void insertWithCourseDesignExerciseId(@Param("fileId") Long fileId, @Param("exerciseId") Long exerciseId, @Param("studentId") Long studentId,@Param("timeDir") String timeDir);

    /**
     * 查询课程设计练习对象，用于删除
     *
     * @param exerciseId 练习id
     * @return 课程设计和练习对象
     */
    FileCourseDesignExercise findByExerciseId(@Param("exerciseId") Long exerciseId);

    /**
     * 删除课程设计和练习关系
     * @param exerciseId 练习id
     */
    void deleteByExerciseId(@Param("exerciseId") Long exerciseId);

    /**
     * 根据学生id和课设练习id获取学生的提交报告的名称和目录
     * @param studentId 学生id
     * @param exerciseId 练习id
     * @return 文件信息对象
     */
    FileStoreInformation getFileInformationByStudentIdAndExerciseId(Long studentId, Long exerciseId);

    /**
     * 更新文件练习的关系的目录
     * @param fileInfoId
     * @param timeDir
     */
    void updateFileTimeDir(@Param("fileInfoId")Long fileInfoId, @Param("timeDir")String timeDir);
}
