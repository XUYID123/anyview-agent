package com.anyview.scheme.service.impl;

import com.anyview.dao.MajorDao;
import com.anyview.entity.College;
import com.anyview.entity.Major;
import com.anyview.entity.School;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.service.CollegeService;
import com.anyview.scheme.service.MajorService;
import com.anyview.scheme.service.SchoolService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author pyc
 * @date 2020/11/10 21:35
 */
@Service
@Transactional
public class MajorServiceImpl extends BaseServiceImpl<Long, Major> implements MajorService {

	@Resource
	private MajorDao majorDao;

	@Resource
	private ClassService classService;

	@Resource
	private CollegeService collegeService;

	@Resource
	private SchoolService schoolService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = majorDao;
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void checkBeforeDelete(Long pk) {
		// 要求这个专业下面没有任何班级
		if (classService.findByMajorId(pk).size() > 0) {
			throw new RuntimeException("请先删除下" + find(pk).getName() + "的所有班级");
		}
	}

	@Override
	public Object getDataById(Long id) {
		Major major = find(id);
		College college = collegeService.find(major.getCollegeId());
		School school = schoolService.find(college.getSchoolId());

		Map<String, Object> data = new HashMap<>();
		data.put("major", major);
		data.put("college", college);
		data.put("school", school);
		return data;
	}

	@Override
	public List<Major> findByCollegeId(Long collegeId) {
		return findList("collegeId", collegeId);
	}

}
