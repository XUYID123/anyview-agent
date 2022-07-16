package com.anyview.user.service.impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.entity.Exercise;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.ExerciseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author pyc
 * @date 2020/11/12 15:53
 */
@Service
@Transactional
public class ExerciseServiceImpl extends BaseServiceImpl<Long, Exercise> implements ExerciseService {

	@Autowired
	private ExerciseDao exerciseDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = exerciseDao;
	}

	@Override
	public List<Exercise> findBySCV(
			Long studentId,
			Long classId,
			Long schemeId
	) {
		Map<String, Object> params = new HashMap<>();
		params.put(ExerciseDao.PARAM_SID, studentId);
		params.put(ExerciseDao.PARAM_CID, classId);
		params.put(ExerciseDao.PARAM_VID, schemeId);
		return findList(params, false);
	}
}
