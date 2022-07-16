package com.anyview.exercise.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.anyview.dao.ClassDao;
import com.anyview.dao.CourseArrangeAndSchemeDao;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.entity.*;
import com.anyview.exercise.service.CourseArrangeAndSchemeService;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CourseArrangeAndSchemeServiceImpl extends BaseServiceImpl<Long, CourseArrangeAndScheme> implements CourseArrangeAndSchemeService {

    @Autowired
    private CourseArrangeAndSchemeDao courseArrangeAndSchemeDao;

    @Autowired
    private CourseArrangeDao courseArrangeDao;

    @Autowired
    private ClassDao classDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = courseArrangeAndSchemeDao;
    }

    @Override
    public List<CourseArrangeAndScheme> findByTidAndVid(Long teacherId,Long schemeId){
         HashMap<String,Object> map = new HashMap<>();
         map.put("TID",teacherId);
         map.put("VID",schemeId);
         return courseArrangeAndSchemeDao.findByTidAndVid(map);
    }

    @Override
    public List<Long> findAllClassIdsBySchemeIdAndSchoolId(Long vid, Long schoolId) {
        return courseArrangeAndSchemeDao.findAllClassIdsBySchemeIdAndSchoolId(vid,schoolId);
    }

    @Override
    public List<CourseArrangeAndScheme> findByCId(Long cId) {
        Map<String,Object> map = new HashMap<>(1);
        map.put("classId", cId);
        return courseArrangeAndSchemeDao.findByParams(map);
    }

    @Override
    public List<String> termListOfTeacher(Long teacherId) {
        return courseArrangeDao.termListOfHomeworkByTeacher(teacherId, AnyviewSystemUtil.getThisTerm());
    }

    @Override
    public List<ClassEntity> classListOfScheme(Long teacherId, Long courseId, Long schemeId, String term) {
        return classDao.findListByHomeworkArrange(term, teacherId, courseId, schemeId);
    }

    @Override
    public Map<String, Object> chooseOfScore(Long teacherId, String term) {
        List<CourseArrangeAndScheme> courseArrangeAndWorkingTables;
        // 查出于当前教师相关的所有课程安排
        if (CourseArrangeAndSchemeService.ALL_TERM.equals(term)) {
            courseArrangeAndWorkingTables = courseArrangeAndSchemeDao.findByTid(teacherId, null);
        } else {
            // 空，当前学期
            if (Objects.isNull(term) || "".equals(term)) {
                term = ExerciseHelper.getCurrentTerm();
            }
            courseArrangeAndWorkingTables = courseArrangeAndSchemeDao.findByTid(teacherId, term);
        }
        //班级-课程表 map
        Map<Long, List<CourseArrangeAndScheme>> classAndArranges = courseArrangeAndWorkingTables
                .stream()
                // 根据教室classId分组
                .collect(Collectors.groupingBy(CourseArrangeAndScheme::getClassId));
        List<ClassEntity> classes = classDao.findListByIds(new ArrayList<>(classAndArranges.keySet()));

        Map<Long, List<Course>> classAndCourses = new HashMap<>();
        Map<Long, Map<Long, List<Scheme>>> courseAndSchemes = new HashMap<>();
        for (ClassEntity entity : classes) {
            //只有班级id和name
            Long classId = entity.getId();
            List<CourseArrangeAndScheme> list = classAndArranges.get(classId);
            classAndCourses.put(classId, list.stream().map(CourseArrangeAndScheme::getCourse).distinct().collect(Collectors.toList()));
            //存在不同班级相同课程但拥有不同作业表 因此 课程-作业表map需要有班级标识
            //课程-作业表 map
            courseAndSchemes.put(classId, list.stream().map(CourseArrangeAndScheme::getScheme).distinct().collect(Collectors.groupingBy(Scheme::getCourseId)));
        }
        Map<String, Object> resMap = new HashMap<>();
        resMap.put("classes", JSON.toJSONString(classes));
        resMap.put("classAndCourses", JSON.toJSONString(classAndCourses, SerializerFeature.DisableCircularReferenceDetect));
        resMap.put("courseAndSchemes", JSON.toJSONString(courseAndSchemes, SerializerFeature.DisableCircularReferenceDetect));
        return resMap;
    }

    @Override
    public List<CourseArrangeAndScheme> findHomeworkArrange(Long teaId, String term, Long courseId, Long schemeId) {
        return courseArrangeAndSchemeDao.findHomeworkArrange(teaId, term, courseId, schemeId);
    }

    @Override
    public List<CourseArrangeAndScheme> findHomeworkArrangeByStu(Long stuId) {
        return courseArrangeAndSchemeDao.findListByStuId(stuId);
    }
}
