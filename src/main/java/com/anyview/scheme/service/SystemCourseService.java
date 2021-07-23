package com.anyview.scheme.service;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dto.ResultDto;
import com.anyview.entity.SystemCourse;
import org.springframework.web.multipart.MultipartFile;
import com.anyview.service.BaseService;

import java.util.HashMap;
import java.util.Map;

public interface SystemCourseService extends BaseService<Long, SystemCourse>{

	ResultDto addOrEdit(SystemCourse systemCourse, MultipartFile file);

	int check(Long id);

}
