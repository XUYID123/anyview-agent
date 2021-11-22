package com.anyview.exercise.service.impl;

import com.anyview.dao.CollegeDao;
import com.anyview.dao.CourseDao;
import com.anyview.entity.College;
import com.anyview.entity.Course;
import com.anyview.entity.CourseArrange;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.exercise.service.CollegeService;
import com.anyview.exercise.service.CourseArrangeAndSchemeService;
import com.anyview.exercise.service.CourseArrangeService;
import com.anyview.exercise.service.CourseService;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CourseServiceImpl extends BaseServiceImpl<Long, Course> implements CourseService {

    @Autowired
    private CourseDao courseDao;

    @Autowired
    private CollegeService collegeService;

    @Autowired
    private CourseArrangeService courseArrangeService;

    @Autowired
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = courseDao;
    }

    @Override
    public Course find(Long courseId){
        Course course = super.find(courseId);
        course.setCollegeName(collegeService.find(course.getCollegeId()).getName());
        return course;
    }

    @Override
    public List<Course> findHasHomeworksByTea(Long teaId, String term) {
        List<CourseArrangeAndScheme> courseArrangeAndSchemes = courseArrangeAndSchemeService.findHomeworkArrange(teaId, term, null, null);
        // 对应课程编排
        for (CourseArrangeAndScheme cas : courseArrangeAndSchemes) {
            cas.setCourseArrange(courseArrangeService.find(cas.getCourseArrangeId()));
        }
        return findHomeworkArrange(courseArrangeAndSchemes);
    }

    @Override
    public List<Course> findHasHomeworksByStu(Long stuId, String term) {
        List<CourseArrangeAndScheme> courseArrangeAndSchemes = courseArrangeAndSchemeService.findHomeworkArrangeByStu(stuId);
        // 对应课程编排
        for (CourseArrangeAndScheme cas : courseArrangeAndSchemes) {
            cas.setCourseArrange(courseArrangeService.find(cas.getCourseArrangeId()));
        }
        courseArrangeAndSchemes = courseArrangeAndSchemes.stream().filter(cas -> term == null || "".equals(term) || cas.getCourseArrange().getTerm().contains(term)).collect(Collectors.toList());
        return findHomeworkArrange(courseArrangeAndSchemes);
    }

    private List<Course> findHomeworkArrange(List<CourseArrangeAndScheme> casList) {
        // 抽取课程id
        List<Long> courseIds = casList
                .stream()
                // 不超过当前学期
                .filter(cas -> cas.getCourseArrange().getTerm().compareTo(AnyviewSystemUtil.getThisTerm()) <= 0)
                .map(cas -> cas.getCourseArrange().getCourseId())
                // 去重
                .distinct()
                .collect(Collectors.toList());
        List<Course> courses = new LinkedList<>();
        for (Long id : courseIds) {
            courses.add(courseDao.find(id));
        }
        // 名字升序
        courses.sort(Comparator.comparing(Course::getName));
        return courses;
    }
}
