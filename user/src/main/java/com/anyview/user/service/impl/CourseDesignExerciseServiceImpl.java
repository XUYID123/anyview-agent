package com.anyview.user.service.impl;

import com.anyview.dao.BaseDao;
import com.anyview.dao.CourseDesignExerciseDao;
import com.anyview.dao.LabExerciseDao;
import com.anyview.entity.CourseDesignExercise;
import com.anyview.entity.LabExercise;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.CourseDesignExerciseService;
import com.anyview.user.service.LabExerciseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Makonike
 * @date 2022-06-01 16:57
 **/
@Service
public class CourseDesignExerciseServiceImpl extends BaseServiceImpl<Long, CourseDesignExercise> implements CourseDesignExerciseService {

    @Resource
    private CourseDesignExerciseDao courseDesignExerciseDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseDesignExerciseDao;
    }

    @Override
    public void insertWithNotCheck(CourseDesignExercise courseDesignExercise) {
        courseDesignExerciseDao.insertIgnore(courseDesignExercise);
    }

    @Override
    public List<CourseDesignExercise> findBySCV(Long studentId, Long classId, Long schemeId) {
        Map<String, Object> params = new HashMap<>(3);
        params.put("studentId", studentId);
        params.put("classId", classId);
        params.put("schemeId", schemeId);
        return findList(params, false);
    }


}
