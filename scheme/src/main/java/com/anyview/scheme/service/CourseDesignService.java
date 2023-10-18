package com.anyview.scheme.service;

import com.anyview.entity.CourseDesign;
import com.anyview.scheme.model.dto.CourseDesignDto;
import com.anyview.service.BaseService;
import org.springframework.web.multipart.MultipartFile;

/**
 * 课程设计service
 * @author cjm
 * @date 2023-10-17
 */

public interface CourseDesignService extends BaseService<Long, CourseDesign> {

    /**
     * 解析excel文件获取题目信息
     * @param excel excel文件
     * @return 解析完成的题目对象
     */
    CourseDesignDto getCourseDesignFromExcel(MultipartFile excel, Integer language);
}
