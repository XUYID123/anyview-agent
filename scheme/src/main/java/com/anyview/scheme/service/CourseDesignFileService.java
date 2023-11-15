package com.anyview.scheme.service;

import com.alibaba.fastjson.JSONObject;
import org.springframework.web.multipart.MultipartFile;

public interface CourseDesignFileService{

    /**
     * 保存学生上传的课设题文档
     * @param multipartFile
     * @param exerciseId
     * @return
     */
    JSONObject saveFile(MultipartFile multipartFile, Long exerciseId);

    /**
     * 删除一个文件
     * @param exerciseId 练习的id
     * @return 是否删除成功
     */
    void deleteFile(Long exerciseId);
}
