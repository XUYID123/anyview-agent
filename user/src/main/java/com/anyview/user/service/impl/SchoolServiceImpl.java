package com.anyview.user.service.impl;

import com.anyview.dao.SchoolDao;
import com.anyview.entity.School;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.CollegeService;
import com.anyview.user.service.SchoolService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @author pyc
 * @date 2020/11/10 21:34
 */
@Service
@Transactional
public class SchoolServiceImpl extends BaseServiceImpl<Long, School> implements SchoolService {

	@Autowired
	private SchoolDao schoolDao;

	@Autowired
	private CollegeService collegeService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = schoolDao;
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void checkBeforeDelete(Long pk) {
		if (collegeService.findBySchoolId(pk).size() > 0) {
			throw new RuntimeException("请先删除" + find(pk).getName() + "下的所有学院");
		}
	}

}
