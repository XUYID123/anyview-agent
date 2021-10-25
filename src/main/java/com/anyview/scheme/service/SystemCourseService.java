package com.anyview.scheme.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.SystemCourse;
import org.springframework.web.multipart.MultipartFile;
import com.anyview.service.BaseService;

import java.util.stream.Collector;

/**
 * 知识点集合相关service
 * @author nbzw
 */
public interface SystemCourseService extends BaseService<Long, SystemCourse>{


    /**
     * 添加或者修改知识点集合
     * @param systemCourse 知识点集合
     * 如果systemCourse中id为null，则添加，如果不为null则修改
     * @param file 存储知识点的file
     * @return 操作是否成功
     */
	ResultDto updateOrInsert(SystemCourse systemCourse, MultipartFile file);


    /**
     * 删除多个知识点集合
     * @param systemCourseIds systemCourseIds
     * @return string
     */
	String delete(Long[] systemCourseIds);

    /**
     * 通过id来获取systemCourse中
     * 该方法会把systemCourse中的Chapter添加上
     * @param id id
     * @return 相应systemCourse
     */
	@Override
    SystemCourse find(Long id);

}
