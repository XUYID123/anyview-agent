package com.anyview.scheme.service;

import com.anyview.entity.College;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 14:34
 */
public interface CollegeService extends BaseService<Long, College> {

	List<College> findBySchoolId(Long schoolId);

}
