package com.anyview.dao;

import com.anyview.entity.FileInformation;
import com.anyview.entity.FileWithExerciseAttachment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-05-23 20:11
 **/
public interface FileExerciseAttachmentDao {

    /**
     * 存储练习文件附件的关联
     * @param archiveId   附件id
     * @param exerciseId  练习id
     */
    void insertArchiveNameWithPracticeExerciseId(@Param("archiveId") Long archiveId,@Param("exerciseId") Long exerciseId);

//    /**
//     * 搜索练习中的附件，只允许解答题提交附件（可能有多个）
//     * @param practiceId 练习id
//     * @param studentId  学生id
//     * @return 附件列表
//     */
//    List<FileWithExerciseAttachment> searchArchiveIdByPracticeId(@Param("practiceId") Long practiceId, @Param("studentId") Long studentId);

    /**
     * 搜索练习答案中的附件，只允许解答题提交附件（可能有多个）
     * @param exerciseId 练习
     * @return 附件列表
     */
    List<FileInformation> searchArchiveByExerciseId(@Param("exerciseId") Long exerciseId);

    /**
     * 根据文件信息id删除
     * @param fileInfoId 文件信息id
     */
    void deleteByFileInfoId(@Param("fileInfoId") Long fileInfoId);

}
