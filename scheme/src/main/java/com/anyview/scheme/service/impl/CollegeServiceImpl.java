package com.anyview.scheme.service.impl;

import com.anyview.dao.CollegeDao;
import com.anyview.entity.College;
import com.anyview.scheme.service.CollegeService;
import com.anyview.scheme.service.TeacherService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 14:35
 */
@Service
@Transactional
public class CollegeServiceImpl extends BaseServiceImpl<Long, College> implements CollegeService {

	@Autowired
	private CollegeDao collegeDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = collegeDao;
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public List<College> findBySchoolId(Long schoolId) {
		return findList("schoolId", schoolId);
	}

}
