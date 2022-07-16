package com.anyview.scheme.service;

import com.anyview.entity.Major;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface MajorService extends BaseService<Long, Major> {

	Object getDataById(Long id);

	List<Major> findByCollegeId(Long collegeId);
}
