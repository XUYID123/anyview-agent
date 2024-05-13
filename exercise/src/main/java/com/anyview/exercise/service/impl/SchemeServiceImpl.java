package com.anyview.exercise.service.impl;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.entity.Scheme;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.CourseArrangeAndSchemeDao;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.entity.CourseArrange;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.exercise.service.CourseArrangeAndSchemeService;
import com.anyview.exercise.service.CourseArrangeService;
import com.anyview.exercise.service.SchemeContentTableService;
import com.anyview.exercise.service.SchemeService;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SchemeServiceImpl extends BaseServiceImpl<Long, Scheme> implements SchemeService {

    @Resource
    private SchemeDao schemeDao;

    @Autowired
    private SchemeContentTableService schemeContentTableService;

    @Autowired
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;

    @Autowired
    private CourseArrangeService courseArrangeService;

    @Resource
    private CourseArrangeDao courseArrangeDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = schemeDao;
    }

    @Override
    public int findNumByVid(Long vid){
        return schemeDao.findNumOfVid(vid);
    }

    @Override
    public Scheme simpleFind(Long vid) {
        return schemeDao.simpleFind(vid);
    }

    @Override
    public List<Scheme> getByCourseId(Long courseId) {
        Map<String, Object> params = new HashMap<>();
        params.put("type", "0");
        params.put("courseId", courseId);
        params.put("status",1);
        return schemeDao.findByParams(params);
    }

    @Override
    public AnyviewPageInfo<Scheme> homeworkListOfTeacher(Long teacherId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        List<Scheme> schemes;
        // 全部学期，不超过当前学期
        if (term == null) {
            schemes = schemeDao.findHomeworkListAtMostThisTermByTeacher(teacherId, AnyviewSystemUtil.getThisTerm(), search);
        } else {
            // 指定学期
            schemes = schemeDao.findHomeworkListByTeacher(teacherId, term, search);
        }
        // 题数
        for (Scheme scheme : schemes) {
            long count = 0;
            if (QuestionEnum.questionKind.CODE_QUESTION.getValue().equals(scheme.getQuestionType())) {
                count = schemeContentTableService.getCountByVid(scheme.getId());
            } else if (QuestionEnum.questionKind.LAB_QUESTION.getValue().equals(scheme.getQuestionType())) {
                count = schemeContentTableService.getLabCountByVid(scheme.getId());
            } else if (QuestionEnum.questionKind.Course_Design_QUESTION.getValue().equals(scheme.getQuestionType())) {
                count = schemeContentTableService.getCourseDesignCountBySchemeId(scheme.getId());
            }
            scheme.setQuestionCount(count);
        }
        schemes.sort(new SortComparator(Scheme.class, sortPropertyName, sortRule, "courseName"));
        return PageUtil.toPage(schemes, pageNumber, pageSize);
    }

    @Override
    public List<Scheme> findByStu(Long stuId, Long courseId, String term) {
        List<CourseArrange> courseArranges = courseArrangeDao.findListBySidCourseIdTerm(stuId, courseId, term);
        return findList(courseArranges);
    }

    @Override
    public List<Scheme> findByTea(Long teaId, Long courseId, String term) {
        Map<String, Object> param = new HashMap<>(3);
        param.put(CourseArrangeDao.PARAM_TEACHER_ID, teaId);
        param.put(CourseArrangeDao.PARAM_COURSE_ID, courseId);
        param.put(CourseArrangeDao.PARAM_TERM, term);
        List<CourseArrange> courseArranges = courseArrangeService.findList(param);
        return findList(courseArranges);
    }

    private List<Scheme> findList(List<CourseArrange> courseArranges) {
        // 不超过当前学期
        courseArranges = courseArranges.stream().filter(ca -> ca.getTerm().compareTo(AnyviewSystemUtil.getThisTerm()) <= 0).collect(Collectors.toList());
        // 作业编排
        List<CourseArrangeAndScheme> courseArrangeAndSchemes = new LinkedList<>();
        for (CourseArrange ca : courseArranges) {
            courseArrangeAndSchemes.addAll(courseArrangeAndSchemeService.findList(CourseArrangeAndSchemeDao.PARAM_CTC_ID, ca.getId()));
        }
        // 作业表
        Set<Long> schemeIds = courseArrangeAndSchemes.stream().map(CourseArrangeAndScheme::getSchemeId).collect(Collectors.toSet());
        List<Scheme> schemes = new LinkedList<>();
        for (Long schemeId : schemeIds) {
            Scheme scheme = schemeDao.find(schemeId);
            // 作业表
            if (scheme.getType().equals(SchemeEnum.typeEnum.working.getValue())) {
                schemes.add(scheme);
            }
        }
        schemes.sort(Comparator.comparing(Scheme::getName));
        return schemes;
    }
}
