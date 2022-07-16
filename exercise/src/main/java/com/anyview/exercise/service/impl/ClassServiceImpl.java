package com.anyview.exercise.service.impl;

import com.anyview.dao.ClassDao;
import com.anyview.dao.CourseArrangeAndSchemeDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.exercise.service.ClassService;
import com.anyview.exercise.service.CourseArrangeAndSchemeService;
import com.anyview.exercise.service.CourseArrangeService;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class ClassServiceImpl extends BaseServiceImpl<Long, ClassEntity> implements ClassService {

    @Autowired
    private ClassDao classDao;

    @Autowired
    private CourseArrangeAndSchemeDao courseArrangeAndSchemeDao;

    @Autowired
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;

    @Autowired
    private CourseArrangeService courseArrangeService;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = classDao;
    }

    @Override
    public List<ClassEntity> findListByCids(List<Long> classIds) {
        return classDao.findListByIds(classIds);
    }

    @Override
    public ResultDto<?> getClassList(Map<String, Object> param) {
        Long teacherId = (Long) param.get("teacherId");
        Long schemeId = (Long) param.get("schemeId");
        Long schoolId = (Long) param.get("schoolId");

        List<Long> classIds;

        if (!Objects.isNull(teacherId)) {
            // 作业表+教师查询班级
            HashMap<String, Object> daoParamMap = new HashMap<>();
            daoParamMap.put("TID",teacherId);
            daoParamMap.put("VID",schemeId);
            classIds =  courseArrangeAndSchemeDao.findByTidAndVid(daoParamMap)
                                                                .stream()
                                                                // 抽取班级classId
                                                                .map(CourseArrangeAndScheme::getClassId)
                                                                .collect(Collectors.toList());
        } else {
            classIds = courseArrangeAndSchemeDao.findAllClassIdsBySchemeIdAndSchoolId(schemeId, schoolId);
        }

        List<ClassEntity> classes = classDao.findListByIds(classIds);
        // 排序
        classes.sort(Comparator.comparing(ClassEntity::getName));
        return ResultDto.buildSuccessData(classes);
    }

    @Override
    public List<ClassEntity> findByCourseArrange(Long teaId, String term, Long courseId, Long schemeId) {
        List<CourseArrangeAndScheme> courseArrangeAndSchemes = courseArrangeAndSchemeService.findHomeworkArrange(teaId, term, courseId, schemeId);
        for (CourseArrangeAndScheme cas : courseArrangeAndSchemes) {
            cas.setCourseArrange(courseArrangeService.find(cas.getCourseArrangeId()));
        }
        Set<Long> classIds = courseArrangeAndSchemes
                .stream()
                // 不超过本学期
                .filter(cas -> cas.getCourseArrange().getTerm().compareTo(AnyviewSystemUtil.getThisTerm()) <= 0)
                .map(CourseArrangeAndScheme::getClassId)
                .collect(Collectors.toSet());
        List<ClassEntity> classEntities = new LinkedList<>();
        for (Long classId : classIds) {
            classEntities.add(classDao.find(classId));
        }
        classEntities.sort(Comparator.comparing(ClassEntity::getName));
        return classEntities;
    }
}
