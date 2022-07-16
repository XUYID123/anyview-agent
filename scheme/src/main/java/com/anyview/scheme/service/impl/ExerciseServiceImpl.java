package com.anyview.scheme.service.impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.entity.Exercise;
import com.anyview.scheme.service.ExerciseService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    public Exercise getExercise(Long questionId, Long schemeId, Long sid) {
        Map<String, Object> params = new HashMap<>(3);
        params.put("pid", questionId);
        params.put("vid", schemeId);
        params.put("sid", sid);
        List<Exercise> exercises = exerciseDao.findByParams(params);
        if (exercises.size()==0){
            return null;
        }else {
            return exercises.get(0);
        }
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
