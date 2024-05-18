package com.anyview.exercise.service;

import com.anyview.entity.FileStoreInformation;

public interface CourseDesignFileService {

     /**
      * 根据学生id和课设练习id获取学生的提交报告的名称和目录
      * @param studentId 学生id
      * @param exerciseId 练习id
      * @return 文件信息对象
      */
     FileStoreInformation getFileInformation(Long studentId, Long exerciseId);
}
